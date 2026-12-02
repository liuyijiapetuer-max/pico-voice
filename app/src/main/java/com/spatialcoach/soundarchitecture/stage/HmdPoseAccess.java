package com.spatialcoach.soundarchitecture.stage;

import com.pico.spatial.core.math.Vector3;
import com.pico.spatial.tracking.hmd.HMDTrackingData;
import com.pico.spatial.tracking.hmd.HMDTrackingProvider;

/** 从官方 HMDTrackingProvider 取最新头显位置。给 Kotlin 调用，避开泛型桥接方法。 */
public final class HmdPoseAccess {
    private HmdPoseAccess() {}

    public static HMDTrackingData latestData(HMDTrackingProvider provider) {
        return provider.getLatestData();
    }

    public static Vector3 positionOrNull(HMDTrackingProvider provider) {
        HMDTrackingData data = latestData(provider);
        if (data == null || data.getHmdPose() == null) {
            return null;
        }
        return data.getHmdPose().getPosition();
    }
}
