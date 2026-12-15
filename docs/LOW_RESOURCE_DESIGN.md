# Resource budget

COLORING targets the Redmi 17 4G 4 GB RAM configuration.

## Runtime rules
- No foreground service in Always On, Custom, or Off. These modes should only send a command when the user changes the setting.
- Adaptive is opt-in and is the only mode allowed to capture the display.
- Adaptive target rate: one sample per second, not continuous video processing.
- Read only the top 12% of the frame; sample at most roughly 32 × 8 points.
- Reuse capture buffers where possible; never keep a history of full-resolution frames.
- Compare the new RGB value with the previous value and skip near-identical hardware writes.
- Release ImageReader, VirtualDisplay, and MediaProjection immediately when Adaptive stops or the display turns off.
- No analytics, network polling, ads, or background update checks.

## Memory target
The color sampler itself uses constant, tiny working memory: integer accumulators only. The screen-capture pipeline must use a small ImageReader queue (maxImages=2), acquireLatestImage(), and immediately close each Image after sampling. No full-frame Bitmap copies should be retained.

## CPU target
The sampler reads a small number of pixels once per second. The hardware controller is event-driven; no busy loops and no per-frame animations.

These are design budgets, not measured benchmarks. Actual RAM/CPU use must be measured on the Redmi 17 4G before claiming exact figures.
