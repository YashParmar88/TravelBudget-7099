package com.travelbudget.app.utils;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.travelbudget.app.R;

/**
 * TravelBudget - Lightweight Loading Skeleton Pulse Helper
 * @author Yash Parmar
 */
public final class SkeletonHelper {

    private SkeletonHelper() {
    }

    public static View showSkeletonIn(ViewGroup container) {
        View skeleton = LayoutInflater.from(container.getContext())
                .inflate(R.layout.layout_skeleton_card, container, false);
        ObjectAnimator anim = ObjectAnimator.ofFloat(skeleton, "alpha", 0.35f, 0.85f);
        anim.setDuration(600);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setRepeatMode(ValueAnimator.REVERSE);
        anim.start();
        skeleton.setTag(anim);
        container.addView(skeleton);
        return skeleton;
    }

    public static void stopSkeleton(View skeleton) {
        if (skeleton != null && skeleton.getTag() instanceof ObjectAnimator) {
            ((ObjectAnimator) skeleton.getTag()).cancel();
        }
    }
}