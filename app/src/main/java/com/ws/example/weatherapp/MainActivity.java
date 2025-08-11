package com.ws.example.weatherapp;

import android.annotation.SuppressLint;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends AppCompatActivity {

    Button Searchbtn;
    TextView DataTv;
    EditText CityET, StateET, CountryET, PincodeET;
    VideoView videoBackground;
    ProgressBar progressBar;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 🔹 Make full screen
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        );

        setContentView(R.layout.activity_main);

        // 🔹 Video background
        videoBackground = findViewById(R.id.videoBackground);
        Uri videoUri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.weather);
        videoBackground.setVideoURI(videoUri);
        videoBackground.setOnPreparedListener(mp -> {
            mp.setLooping(true);
            mp.setVolume(0f, 0f);
        });
        videoBackground.start();

        // 🔹 Bind Views
        Searchbtn = findViewById(R.id.btn);
        CityET = findViewById(R.id.cityET);
        StateET = findViewById(R.id.stateET);
        CountryET = findViewById(R.id.countryET);
        PincodeET = findViewById(R.id.pincodeET);
        DataTv = findViewById(R.id.dataTV);
        progressBar = findViewById(R.id.pr);

        // 🔹 On Search Click
        Searchbtn.setOnClickListener(v -> {
            String city = CityET.getText().toString().trim();
            String state = StateET.getText().toString().trim();
            String country = CountryET.getText().toString().trim();
            String pin = PincodeET.getText().toString().trim();

            if (city.isEmpty() || country.isEmpty()) {
                Toast.makeText(MainActivity.this, "Please enter city and country", Toast.LENGTH_SHORT).show();
                return;
            }

            progressBar.setVisibility(ProgressBar.VISIBLE);
            fetchWeatherData(city, state, country, pin);
        });
    }

    // 🔹 Fetch weather from API
    private void fetchWeatherData(String city, String state, String country, String pincode) {
        new Thread(() -> {
            try {
                String apiKey = "19fdf4775d8d0bc7bf50c09ce29f8595";
                String locationQuery;

                if (!pincode.isEmpty()) {
                    locationQuery = pincode + "," + country;
                } else if (!state.isEmpty()) {
                    locationQuery = city + "," + state + "," + country;
                } else {
                    locationQuery = city + "," + country;
                }

                String urlString = "https://api.openweathermap.org/data/2.5/weather?q=" +
                        locationQuery + "&appid=" + apiKey + "&units=metric";

                URL url = new URL(urlString);
                HttpURLConnection con = (HttpURLConnection) url.openConnection();
                con.setRequestMethod("GET");
                con.setConnectTimeout(5000);
                con.setReadTimeout(5000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(con.getInputStream()));
                StringBuilder result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(result.toString());

                // 🔸 Handle invalid location (cod: 404)
                if (json.has("cod") && json.getInt("cod") == 404) {
                    String message = json.has("message") ? json.getString("message") : "Location not found";
                    runOnUiThread(() -> {
                        progressBar.setVisibility(ProgressBar.GONE);
                        Toast.makeText(MainActivity.this, "Location not found: " + message, Toast.LENGTH_LONG).show();
                    });
                    return;
                }

                // 🔸 Parse valid response
                parseWeatherResponse(result.toString());

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    progressBar.setVisibility(ProgressBar.GONE);
                    Toast.makeText(MainActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    // 🔹 Parse weather data
    private void parseWeatherResponse(String result) {
        try {
            JSONObject jsonObject = new JSONObject(result);
            JSONObject main = jsonObject.getJSONObject("main");
            double temperature = main.getDouble("temp");
            double humidity = main.getDouble("humidity");

            JSONArray weatherArray = jsonObject.getJSONArray("weather");
            String weatherDescription = weatherArray.getJSONObject(0).getString("description");

            String cityName = jsonObject.getString("name");

            runOnUiThread(() -> {
                DataTv.setText("City: " + cityName +
                        "\nTemperature: " + temperature + " °C" +
                        "\nHumidity: " + humidity + "%" +
                        "\nCondition: " + weatherDescription);
                progressBar.setVisibility(ProgressBar.GONE);
            });

        } catch (Exception e) {
            e.printStackTrace();
            runOnUiThread(() -> {
                progressBar.setVisibility(ProgressBar.GONE);
                Toast.makeText(MainActivity.this, "Failed to parse data", Toast.LENGTH_SHORT).show();
            });
        }
    }
}
