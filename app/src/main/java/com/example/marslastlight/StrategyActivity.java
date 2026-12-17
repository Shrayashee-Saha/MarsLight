package com.example.marslastlight;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

/** 2D Top-Down Strategy & Survival Colony Management View (Surviving Mars inspired) */
public class StrategyActivity extends AppCompatActivity {

    private int oxygen = 100, water = 100, energy = 100, credits = 500;
    private int day = 1;

    private TextView txtResources, txtDay;
    private ListView listViewMissions;
    private FrameLayout mapContainer;
    private ColonyMapView mapView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_strategy);

        txtResources = findViewById(R.id.txtResources);
        txtDay = findViewById(R.id.txtDay);
        listViewMissions = findViewById(R.id.listViewMissions);
        mapContainer = findViewById(R.id.mapContainer);

        mapView = new ColonyMapView(this);
        mapView.setListener(building -> Toast.makeText(this, "Inspecting: " + building, Toast.LENGTH_SHORT).show());
        mapContainer.addView(mapView);

        findViewById(R.id.btnNextDay).setOnClickListener(v -> advanceDay());
        findViewById(R.id.btnUpgradeSolar).setOnClickListener(v -> upgradeFacility("Solar Farm", 150));

        setupMissionsList();
        updateUI();
    }

    private void updateUI() {
        txtDay.setText("Turn " + day + " | Day " + day);
        txtResources.setText(String.format("O2: %d | H2O: %d | PWR: %d | $%d",
                oxygen, water, energy, credits));
    }

    private void advanceDay() {
        day++;
        oxygen = Math.max(0, oxygen - 5);
        water = Math.max(0, water - 4);
        energy = Math.max(0, energy - 5);
        credits += 30;

        if (Math.random() < 0.25) {
            Toast.makeText(this, "⚠️ Martian Dust Storm! Power generation dropped.", Toast.LENGTH_LONG).show();
            energy -= 15;
        }

        if (oxygen <= 0 || water <= 0 || energy <= 0) {
            Toast.makeText(this, "💀 Colony life support collapsed! Game Over.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        updateUI();
    }

    private void upgradeFacility(String name, int cost) {
        if (credits >= cost) {
            credits -= cost;
            energy += 25;
            water += 20;
            oxygen += 20;
            Toast.makeText(this, name + " constructed successfully!", Toast.LENGTH_SHORT).show();
            updateUI();
        } else {
            Toast.makeText(this, "Not enough credits!", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupMissionsList() {
        List<String> missionTitles = new ArrayList<>();
        for (int i = 1; i <= LevelConfig.COUNT; i++) {
            LevelConfig lc = LevelConfig.get(i);
            missionTitles.add("Mission " + lc.number + ": " + lc.title + " [" + lc.algorithm + "]");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, missionTitles);
        listViewMissions.setAdapter(adapter);

        listViewMissions.setOnItemClickListener((parent, view, position, id) -> {
            int levelNum = position + 1;
            Intent intent = new Intent(StrategyActivity.this, ColonyGameActivity.class);
            intent.putExtra("level", levelNum);
            startActivity(intent);
        });
    }
}
