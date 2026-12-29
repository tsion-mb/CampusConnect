package campusconnect.service;

import campusconnect.data.*;
import campusconnect.data.ContentRepository.Table;
import campusconnect.i18n.I18n;
import campusconnect.model.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Coordinates small talk, dining, calendar, contacts, navigation and database search. */
public class ChatbotService {
    private final InformationRepository information;
    private final LocationRepository locations;
    private final ConversationRepository conversations;
    private final ContentRepository content;
    private final NavigationService navigation;
    private final CalendarService calendar;
    private final QuestionMatcher matcher = new QuestionMatcher();
    private final Map<Integer, Trip> trips = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Creates the chatbot from the repositories and services it reads.
     * @param i information repository
     * @param l the location
     * @param c conversation repository
     * @param content content tables
     * @param n navigation service
     * @param calendar calendar service
     */
    public ChatbotService(InformationRepository i, LocationRepository l, ConversationRepository c,
                          ContentRepository content, NavigationService n, CalendarService calendar) {
        information = i;
        locations = l;
        conversations = c;
        this.content = content;
        navigation = n;
        this.calendar = calendar;
    }

    /**
     * Builds a reply.
     *
     * @param text answer to show
     * @param mapUrl button instruction such as "nav:start:destination" or "eat:", or null
     * @param answered false when the question should be logged for an administrator
     */
    public record Reply(String text, String mapUrl, boolean answered) { }

    private static boolean has(String q, String regex) {
        return java.util.regex.Pattern.compile(regex).matcher(q).find();
    }

    /**
     * Handles one question with no earlier context.
     *
     * @param question the student's words
     * @return the answer; never null
     */
    public Reply getResponse(String question) { return getResponse(question, new Trip()); }

    /**
     * Handles a student's question within a conversation.
     *
     * @param question the student's words
     * @param trip what the conversation knows about the student's location
     * @return the answer; never null
     */
    public Reply getResponse(String question, Trip trip) {
        String q = question == null ? "" : question.trim();
        if (q.isEmpty()) return new Reply(I18n.t("chat.empty"), null, false);
        var talk = SmallTalk.match(q);
        if (talk.isPresent()) return new Reply(I18n.t(talk.get()), null, true);

        var all = locations.findAll();
        trip.unclearStart = false;
        boolean choosing = trip.choosing;
        trip.choosing = false;
        var parsed = StartParser.parse(q, all, trip.waiting);
        if (parsed.stated()) {
            // A new statement always replaces the old location, even if it cannot be matched.
            trip.start = parsed.places().size() == 1 ? parsed.places().get(0).getId() : null;
            trip.unclearStart = trip.start == null;
            if (StartParser.onlyFiller(parsed.rest())) return located(trip, all);
            q = parsed.rest();
        } else if (choosing && StartParser.bareName(q, all).isPresent()) {
            // The answer to "which one do you mean?"
            return navigation.to(StartParser.bareName(q, all).get(), trip);
        } else if (trip.waiting) {
            var here = StartParser.bareName(q, all);
            if (here.isPresent()) {
                trip.start = here.get().getId();
                return located(trip, all);
            }
        }
        return respond(q, all, trip, parsed.stated());
    }

    /** The student has just said where they are. */
    private Reply located(Trip trip, List<CampusLocation> all) {
        if (trip.start == null) return new Reply(I18n.t("dir.startunknown"),
                trip.destination == null ? null : "ask:" + trip.destination, true);
        var end = all.stream().filter(l -> Objects.equals(l.getId(), trip.destination)).findFirst();
        if (end.isPresent()) return navigation.to(end.get(), trip);
        String here = all.stream().filter(l -> l.getId() == trip.start).map(l -> I18n.place(l.getName())).findFirst().orElse("");
        return new Reply(I18n.t("dir.noted", here), null, true);
    }

    private Reply respond(String q, List<CampusLocation> all, Trip trip, boolean journey) {
        String lower = q.toLowerCase(Locale.ROOT);
        var found = DestinationResolver.find(q, all);
        var meal = dining(lower, found, all, trip);
        if (meal.isPresent()) return meal.get();
        var dates = calendar.answer(lower, EthiopiaTime.now().toLocalDate());
        if (dates.isPresent()) return new Reply(dates.get(), "cal:", true);
        if (has(lower, "contact|e-?mail|phone|\\bcall\\b|office hour")) {
            var contact = contact("admissions");
            if (contact.isPresent()) return contact.get();
        }
        if (has(lower, "portal|consultation")) {
            var contact = contact(lower.contains("portal") ? "portal" : "consult");
            if (contact.isPresent()) return contact.get();
        }

        // Saying where you are and naming another place is a request for the way there.
        boolean wantsWay = DestinationResolver.asksForDirections(q) || (journey && !found.isEmpty());
        var info = matcher.rank(q, information.getAllInformation());
        // A directions question, or a bare place name, is answered by navigation.
        if (wantsWay || (info.isEmpty() && !found.isEmpty())) {
            var way = navigation.answer(q, all, trip);
            if (way.isPresent()) return way.get();
        }
        if (info.isEmpty()) return new Reply(I18n.t("chat.fallback"), null, false);
        InformationItem best = info.get(0).item();
        String link = best.getLocationId() == null ? null : navigation.linkTo(here(trip), best.getLocationId());
        return new Reply(localized(best) + "\n" + I18n.t("chat.source") + ": " + best.getSource(), link, true);
    }

    private static int here(Trip trip) { return trip.start == null ? 0 : trip.start; }

    /** The stored Amharic answer if an administrator supplied one, otherwise English with a notice. */
    private String localized(InformationItem item) {
        if (!I18n.amharic()) return item.getAnswer();
        return information.amharicAnswer(item.getId())
                .orElseGet(() -> I18n.t("chat.untranslated") + "\n" + item.getAnswer());
    }

    private Optional<Reply> dining(String q, List<CampusLocation> found, List<CampusLocation> all, Trip trip) {
        boolean lounge = found.stream().anyMatch(l -> l.getName().equals("Lounge"));
        boolean hall = found.stream().anyMatch(l -> l.getName().equals("Dining Hall"))
                || has(q, "breakfast|lunch|dinner|dining|\\bmeals?\\b");
        boolean hungry = has(q, "\\beat(ing)?\\b|\\bfood\\b|hungry|መመገብ|ምግብ");
        if (lounge && has(q, "\\bopen|\\btime|hour|close|when"))
            return Optional.of(new Reply(I18n.t("eat.loungehours"), link("Lounge", all, trip), true));
        if (hall) return Optional.of(visit("Dining Hall", all, true, trip));
        if (lounge && (hungry || has(q, "^\\W*(the )?lounge\\W*$"))) return Optional.of(visit("Lounge", all, false, trip));
        if (hungry) return Optional.of(new Reply(String.join("\n", I18n.t("eat.options"), "", I18n.t("eat.lounge"),
                I18n.t("eat.dining"), "", I18n.t("eat.which")), "eat:", true));
        return Optional.empty();
    }

    private String link(String name, List<CampusLocation> all, Trip trip) {
        return all.stream().filter(l -> l.getName().equals(name)).findFirst()
                .map(l -> navigation.linkTo(here(trip), l.getId())).orElse(null);
    }

    /** Directions to a dining option, with the meal table and ID reminder for the hall. */
    private Reply visit(String name, List<CampusLocation> all, boolean meals, Trip trip) {
        Reply way = all.stream().filter(l -> l.getName().equals(name)).findFirst()
                .map(l -> navigation.to(l, trip)).orElse(new Reply(I18n.place(name), null, true));
        if (!meals) return way;
        StringBuilder text = new StringBuilder(way.text()).append("\n\n")
                .append(I18n.t("eat.meal")).append(" | ").append(I18n.t("eat.time"));
        DateTimeFormatter f = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
        for (var m : content.all(Table.MEALS))
            text.append('\n').append(I18n.data("eat." + m.get("meal").toLowerCase(Locale.ROOT), m.get("meal"))).append(" | ")
                    .append(LocalTime.parse(m.get("start_time")).format(f)).append(" – ")
                    .append(LocalTime.parse(m.get("end_time")).format(f));
        return new Reply(text.append("\n\n").append(I18n.t("eat.remind")).toString(), way.mapUrl(), true);
    }

    /** Contact details from the contacts table; only the fields that are filled in. */
    private Optional<Reply> contact(String code) {
        return content.all(Table.CONTACTS).stream().filter(c -> c.get("code").equals(code)).findFirst().map(c -> {
            StringBuilder text = new StringBuilder("**" + I18n.data("contact." + code, c.get("name")) + "**\n"
                    + I18n.data("contact." + code + ".d", c.get("description")));
            for (String[] field : new String[][]{{"email", "svc.email"}, {"phone", "svc.phone"}, {"website", "svc.web"}})
                if (!c.get(field[0]).isEmpty()) text.append('\n').append(I18n.t(field[1])).append(": ").append(c.get(field[0]));
            return new Reply(text.toString(), "svc:", true);
        });
    }

    /**
     * Answers and stores both sides of an exchange.
     *
     * @param conversation id to continue, or 0 to start a new one
     * @param shown the text displayed as the student's message
     * @param query the text to search with (the English form of a saved question)
     * @return the conversation id
     */
    public int ask(int conversation, String shown, String query) {
        String q = query.trim();
        if (conversation != 0 && q.matches("(?i)(1|2|the first( one)?|the second( one)?|first|second)")) {
            var earlier = conversations.messages(conversation);
            if (!earlier.isEmpty() && "eat:".equals(earlier.get(earlier.size() - 1).mapUrl()))
                q = q.contains("1") || q.toLowerCase(Locale.ROOT).contains("first") ? "lounge" : "dining hall";
        }
        Trip trip = trip(conversation);
        Reply reply = getResponse(q, trip);
        int id = store(conversation, shown, reply, trip);
        if (!reply.answered()) conversations.logUnanswered(shown.trim());
        return id;
    }

    /**
     * The student picked their location from the list the assistant offered.
     *
     * @param conversation conversation id
     * @param startId where they are
     * @param destinationId where they asked to go
     * @return the conversation id
     */
    public int chooseStart(int conversation, int startId, int destinationId) {
        var start = locations.findById(startId).orElseThrow();
        var end = locations.findById(destinationId).orElseThrow();
        Trip trip = trip(conversation);
        trip.start = startId;
        trip.unclearStart = false;
        return store(conversation, I18n.t("chat.iamat", I18n.place(start.getName())), navigation.to(end, trip), trip);
    }

    private Trip trip(int conversation) {
        return conversation == 0 ? new Trip() : trips.computeIfAbsent(conversation, k -> new Trip());
    }

    private int store(int conversation, String shown, Reply reply, Trip trip) {
        int id = conversation == 0 ? conversations.start(shown.trim()) : conversation;
        trips.put(id, trip);
        conversations.addMessage(id, true, shown.trim(), null);
        conversations.addMessage(id, false, reply.text(), reply.mapUrl());
        return id;
    }

    /**
     * Asks a question and stores the exchange.
     * @param conversation conversation id, or 0 to start one
     * @param question the words asked
     * @return the conversation id
     */
    public int ask(int conversation, String question) { return ask(conversation, question, question); }

    /**
     * Searches the campus locations.
     *
     * @param query part of a name, category, description or nickname
     * @return matching places; all places for a blank query
     */
    public List<CampusLocation> searchLocations(String query) {
        String needle = String.join(" ", QuestionMatcher.words(query));
        List<CampusLocation> all = locations.findAll();
        if (needle.isEmpty()) return all;
        List<CampusLocation> hits = new ArrayList<>(all.stream().filter(l -> String.join(" ",
                QuestionMatcher.words(l.getName() + " " + I18n.place(l.getName()) + " " + l.getCategory() + " "
                        + l.getDepartment() + " " + l.getDescription() + " " + String.join(" ", l.getAliases())))
                .contains(needle)).toList());
        if (hits.isEmpty()) matcher.rank(query, all).forEach(m -> hits.add(m.item()));
        return hits;
    }
}
