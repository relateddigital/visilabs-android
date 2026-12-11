package com.visilabs.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

public class Device {

    private static String mDeviceId;
    private static String mDeviceName;
    private static String mUserAgent;

    private static final String MANUFACTURER_FIELD = "MANUFACTURER";
    private static final String USER_AGENT_TEMP = "Android %s; %s";

    private static final String LOG_TAG = "VisilabsAPI.Device";

    private static final String PREFS_NAME = "VisilabsDevice";
    private static final String PREF_INSTALLATION_ID = "installation_id";

    /**
     * Gets an identifier that is unique per app installation.
     * <p>
     * It is a random UUID stored in the app's private preferences. It is NOT the hardware based
     * Android ID, so it changes when the app data is cleared or the app is reinstalled.
     *
     * @param context Application context
     * @return the installation id
     * @deprecated The SDK does not use this value. It will be removed in a future release.
     */
    @Deprecated
    public static synchronized String getDeviceId(Context context) {
        if (mDeviceId == null) {
            SharedPreferences prefs = context.getApplicationContext()
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String id = prefs.getString(PREF_INSTALLATION_ID, null);
            if (id == null || id.isEmpty()) {
                id = UUID.randomUUID().toString();
                prefs.edit().putString(PREF_INSTALLATION_ID, id).apply();
            }
            mDeviceId = id;
        }
        return mDeviceId;
    }

    /**
     * Gets the model and manufacturer (if possible) of the device.
     *
     * @return the model and manufacturer (if found) of the device
     */
    public static String getDeviceModelAndManufacturer() {
        if (mDeviceName == null) {
            String model = android.os.Build.MODEL;
            String deviceName = model;
            String manufacturer = android.os.Build.MANUFACTURER;
            if (manufacturer != null && !manufacturer.isEmpty()) {
                deviceName = manufacturer + ' ' + model;
            } else {
                VisilabsLog.w(LOG_TAG, "Could not retrieve device manufacturer info");
            }
            mDeviceName = deviceName;
        }
        return mDeviceName;
    }

    /**
     * Gets the custom user agent string.
     *
     * @return the custom user agent string
     */
    public static String getUserAgent() {
        if (mUserAgent == null) {
            mUserAgent = String.format(USER_AGENT_TEMP, android.os.Build.VERSION.RELEASE, getDeviceModelAndManufacturer());
            VisilabsLog.d(LOG_TAG, "UA = " + mUserAgent);
        }
        return mUserAgent;
    }
}
