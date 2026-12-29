# Walking network
Traced from the annotated map. The main road's two drawn edges became one centre line; every other stroke is a pedestrian path. Point positions come from the plotted markers, so distances are estimates.

## Where the route starts
There is no default starting point. It comes from the question ("from the library", "I'm at the gym"), from the list the assistant offers, or from the Start box on the map. It is held in memory for one conversation.

## Judgement calls to check on site
- Where a stroke stops at the road, it was joined to the road. Where two paths cross on the drawing, they are treated as a junction.
- Routes may walk along the main road.
- The letters written inside the road were not treated as paths.
- **Bottom connection**: the line along the top of the shape labelled "back door" would join the Lecture Hall path to the Football Field path. It is stored but switched off.
- **Back Gate**: its recorded coordinates are about 290 m beyond the drawing. That link is switched off, so no route is offered.
- **Administration Building Gate**: the drawing puts it about 70 m from its recorded coordinates. The route and marker follow the drawing; the stored coordinates are unchanged. To use the coordinates instead, clear latitude and longitude of that row under Administrator > Path points.

## Editing
Administrator > Paths: each row joins two path points; set `enabled` to yes or no.
Administrator > Path points: add a shape point with latitude and longitude, then use its code in Paths.
To switch on the Back Gate after checking it, enable both "Unconfirmed" rows. The Back Gate link is a straight line, so add intermediate points if the real path bends.
