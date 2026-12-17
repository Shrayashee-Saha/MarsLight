package com.example.marslastlight.algorithms;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Greedy Activity Selection Algorithm - Mission: Mission Calendar */
public class ActivitySelection {

    public static class Activity {
        public final int start, finish;
        public Activity(int start, int finish) {
            this.start = start;
            this.finish = finish;
        }
    }

    public static List<Activity> selectActivities(List<Activity> activities) {
        if (activities == null || activities.isEmpty()) return Collections.emptyList();
        List<Activity> sorted = new ArrayList<>(activities);
        sorted.sort(Comparator.comparingInt(a -> a.finish));
        activities = sorted;

        List<Activity> selected = new ArrayList<>();
        Activity last = activities.get(0);
        selected.add(last);

        for (int i = 1; i < activities.size(); i++) {
            Activity current = activities.get(i);
            if (current.start >= last.finish) {
                selected.add(current);
                last = current;
            }
        }
        return selected;
    }
}
