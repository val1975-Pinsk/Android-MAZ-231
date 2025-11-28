package com.example.myapp;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.bluetooth.BluetoothManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Message;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.RelativeLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Button;
import android.widget.Toast;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import android.util.Log;
import android.util.DisplayMetrics;

public class MainActivity extends Activity {

    private final static String TAG = "MainActivity";
    BluetoothAdapter btAdapter = null;
    BluetoothDevice btDevice = null;
    ConnectThread mConnectThread;
    ConnectedThread mConnectedThread;
//  MAC-адрес нашего модуля.
    private static String MACaddress = "98:D3:31:F5:A0:3D";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        TextView fl = (TextView) findViewById (R.id.fuelLevel);
        Log.i(TAG, "onCreate");
        btAdapter = BluetoothAdapter.getDefaultAdapter ();
        if (btAdapter == null) {
            errorExit ("btAdapter", "dos not supported.");
        } else {
            if (!btAdapter.isEnabled ()) {
                Intent enableBtIntent = new Intent (btAdapter.ACTION_REQUEST_ENABLE);
                startActivityForResult (enableBtIntent, 1);
            }
            btDevice = btAdapter.getRemoteDevice(MACaddress);
        }
        mConnectThread = new ConnectThread (btDevice);
        mConnectThread.start ();

    }// onCreate
    private void setDrawable () {
        //imageView.setImageResource (R.drawable.shape);
    }// setDrawable

    @Override
    protected void onDestroy(){
        super.onDestroy();
        Log.d(TAG, "onDestroy");
        mConnectThread.cancel ();
    }
    @Override
    protected void onStop(){
        super.onStop();
        Log.d(TAG, "onStop");
    }
    @Override
    protected void onStart(){
        super.onStart();
        Log.d(TAG, "onStart");
    }
    @Override
    protected void onPause(){
        super.onPause();
        Log.d(TAG, "onPause");
    }
    @Override
    protected void onResume(){
        super.onResume();
        Log.d(TAG, "onResume");
    }
    @Override
    protected void onRestart(){
        super.onRestart();
        Log.d(TAG, "onRestart");
    }
//  Воздействуем на переднюю дверь.
    public void ProcessDoor_1 (View v){
        byte outByte = 1;
        mConnectedThread.write (outByte);
        //mConnectedThread.readBuffer ();
    }
//  Функция ProcessDoor_1 закончена.

//  Воздействуем на заднюю дверь.
    public void ProcessDoor_2 (View v){
        byte outByte = 2;
        //mConnected.write (outByte);
    }
//  Функция ProcessDoor_2 закончена.

//  Воздействуем на обе двери.
    public void ProcessDoor_12 (View v){

        String TAG = "ProcessDoor_12";
        byte outByte = 3;
        //mConnected.write (outByte);
        //mBluetoothSerice.write (outByte);
    }
//  ProcessDoor_12

    private void errorExit (String title, String message){
        Toast.makeText (getBaseContext (), title + " - " + message, Toast.LENGTH_LONG).show ();
        finish ();
    }// errorExit

    private class ConnectThread extends Thread {
        private final BluetoothSocket mmSocket;
        private final BluetoothDevice mmDevice;
        private static final UUID MY_UUID = UUID.fromString ("00001101-0000-1000-8000-00805F9B34FB");

        public ConnectThread (BluetoothDevice device) {
            BluetoothSocket tmp = null;
            mmDevice = device;
            try {
                tmp = device.createRfcommSocketToServiceRecord (MY_UUID);
            } catch (IOException e) {}
            mmSocket = tmp;
        }

        public void run () {
            btAdapter.cancelDiscovery ();
            try {
                mmSocket.connect ();
            } catch (IOException connectException) {
                try {
                    mmSocket.close ();
                } catch (IOException closeException) {}
                return;
            }
            MainActivity.this.runOnUiThread (() -> {
                TextView fl = findViewById (R.id.connStatus);
                fl.setText ("ПОДКЛЮЧЕН");
            });
            mConnectedThread = new ConnectedThread (mmSocket);
            mConnectedThread.start ();
        }// run

        public void cancel () {
            try {
                mmSocket.close ();
            } catch (IOException e) {}
        }// cancel
    }// ConnectTread

    private class ConnectedThread extends Thread {
        private final BluetoothSocket mmSocket;
        private final InputStream mmInStream;
        private final OutputStream mmOutStream;
        private final String TAG = "ConnectedThread";
        String strSrc = null;

        public ConnectedThread (BluetoothSocket socket) {
            mmSocket = socket;
            InputStream tmpIn = null;
            OutputStream tmpOut = null;
            try {
                tmpIn = socket.getInputStream ();
                tmpOut = socket.getOutputStream ();
            } catch (IOException e) {}
            mmInStream = tmpIn;
            mmOutStream = tmpOut;
        }// Constructor

        public void run () {
            int bytes = 0;
            int startOfStr, endOfStr;
            while (true) {
                try {
                    bytes = mmInStream.available ();
                    if (bytes == 0) {
                        // try {
                        //     Thread.sleep (10);
                        // } catch (InterruptedException e) {}
                        continue;
                    }
                    byte [] buffer = new byte [bytes];
                    bytes = mmInStream.read (buffer);
                    strSrc = new String (buffer, "UTF-8");
                    startOfStr = strSrc.indexOf ('#') + 1;
                    endOfStr = strSrc.indexOf (':');
                    if ((endOfStr == -1)||(startOfStr == -1)) {
                        continue;
                    }
                    //endOfStr = startOfStr + 3;
                    String strPrint = strSrc.substring (startOfStr, endOfStr);
                    updateFuelLevel (strPrint);
                    endOfStr = -1;
                } catch (IOException e) {
                    break;
                }
            }
        }// run

        public void write (byte outByte) {
            try {
                mmOutStream.write (outByte);
            } catch (IOException e) {}
        }// write

        public void cancel () {
            try {
                mmSocket.close ();
            } catch (IOException e) {}
        }// cancel

        public void updateFuelLevel (String strFuelLevelVal) {
            MainActivity.this.runOnUiThread (() -> {
                if (strFuelLevelVal.indexOf (".") < 1) return;
                DisplayMetrics dm = new DisplayMetrics ();// Получаем метрику экрана.
                dm = getResources ().getDisplayMetrics ();// Определение количества пикселей на 1dp. dm.xdpi - dpi для устройства, на котором работает программа.
                int scale = (int) dm.xdpi / 160;
                TextView fl = findViewById (R.id.fuelLevel);
                String strFuelLevelValSubstr = strFuelLevelVal.substring (0, 3);
                fl.setText (strFuelLevelValSubstr);
                double doubleFuelLevelValFromStr = Double.valueOf(strFuelLevelVal).doubleValue ();
                double coeff = 3.3 / doubleFuelLevelValFromStr;             // Расчет коэффициента
                double fuelLevelValue = (200 * scale)/ coeff;
                ImageView fuelLevelBar = (ImageView) findViewById (R.id.fuelLevelBar);
                android.view.ViewGroup.LayoutParams params = fuelLevelBar.getLayoutParams();
                params.width = (int) fuelLevelValue;
                fuelLevelBar.setLayoutParams (params);
            });
        }// updateFuelLevel

    }// ConnectedThread
}// MainActivity
