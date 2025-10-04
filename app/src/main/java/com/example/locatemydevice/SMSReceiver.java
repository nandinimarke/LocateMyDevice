package com.example.locatemydevice;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.widget.Toast;

import android.Manifest;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import android.telephony.CellInfo;
import android.telephony.CellInfoGsm;
import android.telephony.CellInfoLte;
import android.telephony.CellIdentityGsm;
import android.telephony.CellIdentityLte;

import java.util.List;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;

import android.net.Uri;

import android.net.wifi.WifiManager;
import android.net.wifi.WifiInfo;

import android.media.Ringtone;
import android.media.RingtoneManager;

public class SMSReceiver extends BroadcastReceiver{
    @Override
    public void onReceive(Context context, Intent intent)   // This method is called automatically when a broadcast is received like an incoming SMS.
    {
        /* Listens for incoming SMS messages.
        Converts raw data into readable text.
        Displays the sender and content via a toast.
        Prepares for adding custom behavior like handling SMS commands. */

        Bundle bundle = intent.getExtras();
        // The getExtras() is used to retrieve additional data in a Bundle object that was attached to an Intent.
        // It allows to extract key-value pairs passed along with the Intent
        // When an SMS is received, the Intent sent by the system includes extras such as: pdus and format

        if(bundle != null){
            Object[] pdus = (Object[]) bundle.get("pdus"); //pdus (Protocol Data Units): raw bytes or Low-level representation of SMS messages.

            //format: Required to properly decode the PDU into a readable SmsMessage
            String format = bundle.getString("format");

            // Convert Each PDU to SmsMessage
            if(pdus != null){
                // Loops through each PDU, converting it into a readable SmsMessage object using createFromPdu()
                for(Object pdu : pdus){
                    SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu, format);

                    String sender = sms.getDisplayOriginatingAddress(); // gives the sender's phone number.
                    String message = sms.getMessageBody();  // extracts the actual SMS text.

                    // Temporary toast to show it's working
                    Toast.makeText(context, "SMS from: " + sender + "\n" + message, Toast.LENGTH_LONG).show();

                    // Parse command and act on it
                    // split message into parts
                    String[] parts = message.trim().split("\\s+");  // Splits the string wherever it finds one or more whitespace characters (space, tab, newline)

                    if(parts.length >= 3){
                        String activation = parts[0];
                        String password = parts[1];
                        String command = parts[2];

                        // Only respond to correct activation LMD and password
                        if(activation.equalsIgnoreCase("LMD") && password.equals("0000")){  //The equalsIgnoreCase() method in Java is used to compare two strings for equality, ignoring case differences (uppercase vs lowercase).
                            switch(command.toLowerCase()){
                                case "locate":
                                    Toast.makeText(context, "Command Received: LOCATE", Toast.LENGTH_LONG).show();
                                    // TODO: Add location logic
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                                            == PackageManager.PERMISSION_GRANTED) {

                                        FusedLocationProviderClient locationClient = LocationServices.getFusedLocationProviderClient(context);

                                        locationClient.getLastLocation().addOnSuccessListener(location -> {
                                            if (location != null) {
                                                double lat = location.getLatitude();
                                                double lon = location.getLongitude();

                                                String reply = "GPS coordinates are:\nLatitude: " + lat +
                                                        "\nLongitude: " + lon +
                                                        "\nhttps://www.openstreetmap.org/?mlat=" + lat + "&mlon=" + lon;

                                                SmsManager smsManager = SmsManager.getDefault();
                                                smsManager.sendTextMessage(sender, null, reply, null, null);
                                            } else {
                                                SmsManager smsManager = SmsManager.getDefault();
                                                smsManager.sendTextMessage(sender, null, "Location not available (null)", null, null);
                                            }
                                        });

                                    } else {
                                        SmsManager smsManager = SmsManager.getDefault();
                                        smsManager.sendTextMessage(sender, null, "Location permission not granted.", null, null);
                                    }
                                    break;

                                case "battery":
                                    Toast.makeText(context, "Command received: BATTERY", Toast.LENGTH_LONG).show();

                                    Intent batteryIntent = context.registerReceiver(null,
                                            new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));

                                    if(batteryIntent != null)
                                    {
                                        int level  = batteryIntent.getIntExtra("level", -1);
                                        int scale = batteryIntent.getIntExtra("scale", -1);
                                        int status = batteryIntent.getIntExtra("status", -1);

                                        float batteryPct = (level / (float) scale) * 100;

                                        String chargingStatus;
                                        switch(status)
                                        {
                                            case android.os.BatteryManager.BATTERY_STATUS_CHARGING:
                                                chargingStatus = "Charging";
                                                break;
                                            case android.os.BatteryManager.BATTERY_STATUS_FULL:
                                                chargingStatus = "Full";
                                                break;
                                            case android.os.BatteryManager.BATTERY_STATUS_DISCHARGING:
                                                chargingStatus = "Discharging";
                                                break;
                                            case android.os.BatteryManager.BATTERY_STATUS_NOT_CHARGING:
                                                chargingStatus = "Not charging";
                                                break;
                                            default:
                                                chargingStatus = "Unknown";
                                        }
                                        String batteryInfo = "Battery: " + (int) batteryPct + "%\nStatus: " + chargingStatus;

                                        SmsManager.getDefault().sendTextMessage(sender, null, batteryInfo, null, null);

                                    }
                                    else
                                    {
                                        SmsManager.getDefault().sendTextMessage(sender, null, "Battery info not available", null, null);
                                    }
                                    break;

                                case "cellinfo":
                                    Toast.makeText(context, "Command received: CELLINFO", Toast.LENGTH_LONG).show();

                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                                            == PackageManager.PERMISSION_GRANTED) {

                                        android.telephony.TelephonyManager telephonyManager =
                                                (android.telephony.TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);

                                        if (telephonyManager != null) {
                                            StringBuilder cellInfoText = new StringBuilder();

                                            // Get cell tower info
                                            List<CellInfo> cellInfoList = telephonyManager.getAllCellInfo();

                                            if (cellInfoList != null && !cellInfoList.isEmpty()) {
                                                for (CellInfo cellInfo : cellInfoList) {
                                                    if (cellInfo instanceof CellInfoGsm) {
                                                        CellInfoGsm gsm = (CellInfoGsm) cellInfo;
                                                        CellIdentityGsm id = gsm.getCellIdentity();
                                                        cellInfoText.append("GSM - CID: ").append(id.getCid())
                                                                .append(", LAC: ").append(id.getLac())
                                                                .append(", MCC: ").append(id.getMcc())
                                                                .append(", MNC: ").append(id.getMnc()).append("\n");
                                                    } else if (cellInfo instanceof CellInfoLte) {
                                                        CellInfoLte lte = (CellInfoLte) cellInfo;
                                                        CellIdentityLte id = lte.getCellIdentity();
                                                        cellInfoText.append("LTE - CI: ").append(id.getCi())
                                                                .append(", TAC: ").append(id.getTac())
                                                                .append(", MCC: ").append(id.getMcc())
                                                                .append(", MNC: ").append(id.getMnc()).append("\n");
                                                    }
                                                    // You can add support for WCDMA, CDMA, NR (5G) similarly
                                                }
                                            } else {
                                                cellInfoText.append("No cell info available.");
                                            }

                                            SmsManager.getDefault().sendTextMessage(sender, null,
                                                    cellInfoText.toString(), null, null);
                                        }
                                    } else {
                                        SmsManager.getDefault().sendTextMessage(sender, null,
                                                "Cell info permission not granted", null, null);
                                    }
                                    break;

                                case "lock":
                                    DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
                                    ComponentName adminComponent = new ComponentName(context, DeviceAdminReceiver.class);

                                    if (dpm.isAdminActive(adminComponent)) {
                                        dpm.lockNow(); // 🔒 Lock the screen immediately
                                        SmsManager.getDefault().sendTextMessage(sender, null, "Device locked successfully.", null, null);
                                    }
                                    else
                                    {
                                        SmsManager.getDefault().sendTextMessage(sender, null, "Device admin not active. Please activate.", null, null);
                                    }
                                    break;

                                case "callme":
                                    Toast.makeText(context, "Command Received: CALLME", Toast.LENGTH_SHORT).show();

                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
                                            == PackageManager.PERMISSION_GRANTED) {

                                        Intent callIntent = new Intent(Intent.ACTION_CALL);
                                        callIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK); // Required when starting activity from BroadcastReceiver
                                        callIntent.setData(Uri.parse("tel:" + sender));

                                        context.startActivity(callIntent);

                                    } else {
                                        SmsManager.getDefault().sendTextMessage(sender, null, "Permission to make phone calls not granted.", null, null);
                                    }
                                    break;

                                case "wifi":
                                    Toast.makeText(context, "Command Received: WIFI", Toast.LENGTH_SHORT).show();

                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                                            == PackageManager.PERMISSION_GRANTED) {

                                        WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                                        WifiInfo wifiInfo = wifiManager.getConnectionInfo();

                                        if (wifiInfo != null && wifiInfo.getNetworkId() != -1) {
                                            String ssid = wifiInfo.getSSID();
                                            String bssid = wifiInfo.getBSSID();
                                            int rssi = wifiInfo.getRssi(); // signal strength in dBm

                                            String wifiDetails = "Wi-Fi Info:\nSSID: " + ssid +
                                                    "\nBSSID: " + bssid +
                                                    "\nSignal: " + rssi + " dBm";

                                            SmsManager.getDefault().sendTextMessage(sender, null, wifiDetails, null, null);
                                        } else {
                                            SmsManager.getDefault().sendTextMessage(sender, null, "Not connected to any Wi-Fi network.", null, null);
                                        }

                                    } else {
                                        SmsManager.getDefault().sendTextMessage(sender, null, "Location permission not granted.", null, null);
                                    }
                                    break;

                                case "ring":
                                    Toast.makeText(context, "Command Received: RING", Toast.LENGTH_SHORT).show();

                                    try {
                                        Uri ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
                                        Ringtone ringtone = RingtoneManager.getRingtone(context, ringtoneUri);

                                        if (ringtone != null && !ringtone.isPlaying()) {
                                            ringtone.play();
                                            SmsManager.getDefault().sendTextMessage(sender, null, "Ringing now...", null, null);
                                        } else {
                                            SmsManager.getDefault().sendTextMessage(sender, null, "Unable to play ringtone.", null, null);
                                        }
                                    } catch (Exception e) {
                                        SmsManager.getDefault().sendTextMessage(sender, null, "Error playing ringtone: " + e.getMessage(), null, null);
                                    }
                                    break;

                                // Add more cases as needed

                                default:
                                    Toast.makeText(context, "Unknown command", Toast.LENGTH_SHORT).show();
                                    break;
                            }
                        }
                        else{
                            Toast.makeText(context, "Invalid activation or password", Toast.LENGTH_SHORT).show();
                        }
                    }
                    else {
                        Toast.makeText(context, "Invalid SMS format", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        }
    }
}
