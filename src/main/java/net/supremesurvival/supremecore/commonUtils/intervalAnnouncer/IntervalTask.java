package net.supremesurvival.supremecore.commonUtils.intervalAnnouncer;

import java.util.List;
import java.util.Random;

public class IntervalTask implements Runnable {
    private final IntervalAnnouncer announcer;
    private final Random randomGen = new Random();

    public IntervalTask(IntervalAnnouncer instance) {
        this.announcer = instance;
    }

    public void run() {
        List<String> list = IntervalAnnouncer.announcements;
        if (list == null || list.isEmpty()) {
            return;
        }

        String send;
        if (IntervalAnnouncer.random) {
            // Keep one Random instance; only re-roll to avoid repeating the
            // previous pick when the list has more than one entry.
            int s = this.randomGen.nextInt(list.size());
            if (list.size() > 1 && IntervalAnnouncer.rLast == s) {
                s = this.randomGen.nextInt(list.size());
            }
            IntervalAnnouncer.rLast = s;
            send = list.get(s);
        } else {
            if (IntervalAnnouncer.count >= list.size()) {
                IntervalAnnouncer.count = 0;
            }
            send = list.get(IntervalAnnouncer.count);
            IntervalAnnouncer.count++;
        }

        // IntervalTask is always scheduled on the main thread (runTaskTimer),
        // so the announcement can run directly without an async-to-sync hop.
        new AnnounceTask(this.announcer, send).run();
    }
}
