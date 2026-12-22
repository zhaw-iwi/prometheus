# Experiment V2 camera and movement

One person sits in front of a laptop. Chat uses text only. Starting the
optional camera asks for video with audio disabled. A denied or failed
camera leaves typing available. Do not bring another person into view.

The browser downloads detector code and weights from jsDelivr, GitHub Pages
and Google. See `public/hri-study/camera-models.js` for exact sources. Images
stay local. Person counts, expression estimates, hand observations, timestamps
and confidence can reach the server. Relevant observations may reach the
text provider. A facial expression estimate cannot establish an emotion.

`camera.js` samples distinct frames. A hand must leave view for two frames
before a fresh sign can count. Three matching frames at confidence 0.65 or
higher are required. Thumbs up, thumbs down and open palm are supported.
A held sign cannot repeat. A changed scope requires a fresh release.
The server checks context, freshness, round and accepted revision. Ordinary
observations refresh around ten seconds apart with separate release and
sign submissions. The interaction has a 400 visual receipt bound.

Each participant page refresh anchors camera timestamps to the server time
returned with the page. The browser measures elapsed time from receipt with
its monotonic clock. It timestamps a frame before running the detectors,
so processing and network delays still count toward the server's freshness
checks. This applies to observations and hand signs. The server still rejects
observations over 15 seconds old or more than two seconds in the future.

A background observation leaves the text field available. A submitted
message waits for the current save before obtaining a fresh turn version.
Stop can interrupt the wait. Leaving invalidates the queued send.

Demonstration and play use different scopes. L2 can agree one sign for a
clue. L3 can add a visible movement alongside it. The camera observes the
player. The digital robot performs the acknowledgement. Simulation events
carry arena provenance. They are separate from camera observations.

Record recognition, delivered text and rendered movement separately.
Check Robot, Details, reduced motion, hidden views and graphics fallback.
Generated frames and scripted signs exercise software behaviour. The
[rehearsal](REHEARSAL.md) checks real hardware and comprehension separately.
