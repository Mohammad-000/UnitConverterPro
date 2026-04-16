package com.example.unitconverterpro;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private TextInputEditText inputValue;
    private AutoCompleteTextView fromUnit, toUnit;
    private TextView resultText;
    private ChipGroup categoryChipGroup;
    private MaterialButton swapBtn;
    private View btnCopy;
    private LinearLayout historyContainer;
    private TextView emptyHistoryText;

    private String currentCategory = "Length";
    private final DecimalFormat df = new DecimalFormat("#.######");
    private final List<String> historyList = new ArrayList<>();
    private static final int MAX_HISTORY = 5;

    private final Map<String, String[]> unitsMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeUnits();
        initViews();
        setupListeners();
        updateUnitSpinners();
    }

    private void initializeUnits() {
        unitsMap.put("Length", new String[]{"Millimeters (mm)", "Centimeters (cm)", "Meters (m)", "Kilometers (km)", "Inches (in)", "Feet (ft)", "Yards (yd)", "Miles (mi)"});
        unitsMap.put("Weight", new String[]{"Grams (g)", "Kilograms (kg)", "Milligrams (mg)", "Pounds (lb)", "Ounces (oz)", "Metric Tons (t)"});
        unitsMap.put("Temp", new String[]{"Celsius (°C)", "Fahrenheit (°F)", "Kelvin (K)"});
        unitsMap.put("Volume", new String[]{"Milliliters (ml)", "Liters (l)", "Gallons (gal)", "Cups", "Quarts (qt)", "Pints (pt)"});
        unitsMap.put("Time", new String[]{"Seconds", "Minutes", "Hours", "Days", "Weeks", "Months", "Years"});
        unitsMap.put("Storage", new String[]{"Bytes (B)", "Kilobytes (KB)", "Megabytes (MB)", "Gigabytes (GB)", "Terabytes (TB)"});
    }

    private void initViews() {
        inputValue = findViewById(R.id.inputValue);
        fromUnit = findViewById(R.id.fromUnit);
        toUnit = findViewById(R.id.toUnit);
        resultText = findViewById(R.id.result);
        categoryChipGroup = findViewById(R.id.categoryChipGroup);
        swapBtn = findViewById(R.id.swapBtn);
        btnCopy = findViewById(R.id.btnCopy);
        historyContainer = findViewById(R.id.historyContainer);
        emptyHistoryText = findViewById(R.id.emptyHistoryText);

        inputValue.setText("1");
    }

    private void setupListeners() {
        categoryChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipLength) currentCategory = "Length";
            else if (checkedId == R.id.chipWeight) currentCategory = "Weight";
            else if (checkedId == R.id.chipTemp) currentCategory = "Temp";
            else if (checkedId == R.id.chipVolume) currentCategory = "Volume";
            else if (checkedId == R.id.chipTime) currentCategory = "Time";
            else if (checkedId == R.id.chipStorage) currentCategory = "Storage";
            
            updateUnitSpinners();
            performConversion();
        });

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { 
                performConversion(); 
            }
            @Override public void afterTextChanged(Editable s) {}
        };

        inputValue.addTextChangedListener(watcher);
        fromUnit.setOnItemClickListener((parent, view, position, id) -> performConversion());
        toUnit.setOnItemClickListener((parent, view, position, id) -> performConversion());

        setupShortcuts();

        swapBtn.setOnClickListener(v -> {
            String from = fromUnit.getText().toString();
            String to = toUnit.getText().toString();
            fromUnit.setText(to, false);
            toUnit.setText(from, false);
            performConversion();
        });

        btnCopy.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Conversion Result", resultText.getText().toString());
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "Copied to clipboard!", Toast.LENGTH_SHORT).show();
            addToHistory();
        });
    }

    private void setupShortcuts() {
        findViewById(R.id.shortcut1).setOnClickListener(v -> applyShortcut("Length", "1", "Kilometers (km)", "Miles (mi)"));
        findViewById(R.id.shortcut2).setOnClickListener(v -> applyShortcut("Temp", "100", "Celsius (°C)", "Fahrenheit (°F)"));
        findViewById(R.id.shortcut3).setOnClickListener(v -> applyShortcut("Weight", "1", "Kilograms (kg)", "Pounds (lb)"));
        findViewById(R.id.shortcut4).setOnClickListener(v -> applyShortcut("Storage", "1", "Gigabytes (GB)", "Megabytes (MB)"));
    }

    private void applyShortcut(String category, String value, String from, String to) {
        int chipId = R.id.chipLength;
        if (category.equals("Weight")) chipId = R.id.chipWeight;
        else if (category.equals("Temp")) chipId = R.id.chipTemp;
        else if (category.equals("Volume")) chipId = R.id.chipVolume;
        else if (category.equals("Time")) chipId = R.id.chipTime;
        else if (category.equals("Storage")) chipId = R.id.chipStorage;

        categoryChipGroup.check(chipId);
        inputValue.setText(value);
        fromUnit.setText(from, false);
        toUnit.setText(to, false);
        performConversion();
    }

    private void updateUnitSpinners() {
        String[] units = unitsMap.get(currentCategory);
        if (units != null) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, units);
            fromUnit.setAdapter(adapter);
            toUnit.setAdapter(adapter);
            fromUnit.setText(units[0], false);
            toUnit.setText(units[1], false);
        }
    }

    private void performConversion() {
        String inputStr = inputValue.getText().toString();
        if (inputStr.isEmpty()) {
            resultText.setText("0.0");
            return;
        }

        try {
            double value = Double.parseDouble(inputStr);
            String from = fromUnit.getText().toString();
            String to = toUnit.getText().toString();
            double result = convert(value, from, to, currentCategory);
            resultText.setText(df.format(result));
        } catch (NumberFormatException e) {
            resultText.setText("0.0");
        }
    }

    private void addToHistory() {
        String input = inputValue.getText().toString();
        String from = fromUnit.getText().toString();
        String to = toUnit.getText().toString();
        String result = resultText.getText().toString();
        
        if (input.isEmpty()) return;
        
        String entry = input + " " + from + " = " + result + " " + to;
        
        // Avoid duplicate consecutive entries
        if (!historyList.isEmpty() && historyList.get(0).equals(entry)) return;

        historyList.add(0, entry);
        if (historyList.size() > MAX_HISTORY) {
            historyList.remove(historyList.size() - 1);
        }
        updateHistoryUI();
    }

    private void updateHistoryUI() {
        historyContainer.removeAllViews();
        if (historyList.isEmpty()) {
            historyContainer.addView(emptyHistoryText);
            return;
        }

        for (String item : historyList) {
            TextView tv = new TextView(this);
            tv.setText(item);
            tv.setPadding(0, 8, 0, 8);
            tv.setTextColor(getResources().getColor(R.color.text_secondary));
            tv.setTextSize(14);
            historyContainer.addView(tv);
        }
    }

    private double convert(double value, String from, String to, String category) {
        if (from.equals(to)) return value;

        switch (category) {
            case "Length": return convertLength(value, from, to);
            case "Weight": return convertWeight(value, from, to);
            case "Temp": return convertTemp(value, from, to);
            case "Volume": return convertVolume(value, from, to);
            case "Time": return convertTime(value, from, to);
            case "Storage": return convertStorage(value, from, to);
            default: return value;
        }
    }

    private double convertLength(double value, String from, String to) {
        Map<String, Double> toMeters = new HashMap<>();
        toMeters.put("Millimeters (mm)", 0.001);
        toMeters.put("Centimeters (cm)", 0.01);
        toMeters.put("Meters (m)", 1.0);
        toMeters.put("Kilometers (km)", 1000.0);
        toMeters.put("Inches (in)", 0.0254);
        toMeters.put("Feet (ft)", 0.3048);
        toMeters.put("Yards (yd)", 0.9144);
        toMeters.put("Miles (mi)", 1609.34);
        return value * toMeters.get(from) / toMeters.get(to);
    }

    private double convertWeight(double value, String from, String to) {
        Map<String, Double> toGrams = new HashMap<>();
        toGrams.put("Grams (g)", 1.0);
        toGrams.put("Kilograms (kg)", 1000.0);
        toGrams.put("Milligrams (mg)", 0.001);
        toGrams.put("Pounds (lb)", 453.592);
        toGrams.put("Ounces (oz)", 28.3495);
        toGrams.put("Metric Tons (t)", 1000000.0);
        return value * toGrams.get(from) / toGrams.get(to);
    }

    private double convertTemp(double value, String from, String to) {
        double celsius;
        if (from.startsWith("Celsius")) celsius = value;
        else if (from.startsWith("Fahrenheit")) celsius = (value - 32) * 5/9;
        else celsius = value - 273.15;

        if (to.startsWith("Celsius")) return celsius;
        else if (to.startsWith("Fahrenheit")) return celsius * 9/5 + 32;
        else return celsius + 273.15;
    }

    private double convertVolume(double value, String from, String to) {
        Map<String, Double> toLiters = new HashMap<>();
        toLiters.put("Milliliters (ml)", 0.001);
        toLiters.put("Liters (l)", 1.0);
        toLiters.put("Gallons (gal)", 3.78541);
        toLiters.put("Cups", 0.236588);
        toLiters.put("Quarts (qt)", 0.946353);
        toLiters.put("Pints (pt)", 0.473176);
        return value * toLiters.get(from) / toLiters.get(to);
    }

    private double convertTime(double value, String from, String to) {
        Map<String, Double> toSeconds = new HashMap<>();
        toSeconds.put("Seconds", 1.0);
        toSeconds.put("Minutes", 60.0);
        toSeconds.put("Hours", 3600.0);
        toSeconds.put("Days", 86400.0);
        toSeconds.put("Weeks", 604800.0);
        toSeconds.put("Months", 2628000.0);
        toSeconds.put("Years", 31536000.0);
        return value * toSeconds.get(from) / toSeconds.get(to);
    }

    private double convertStorage(double value, String from, String to) {
        Map<String, Double> toBytes = new HashMap<>();
        toBytes.put("Bytes (B)", 1.0);
        toBytes.put("Kilobytes (KB)", 1024.0);
        toBytes.put("Megabytes (MB)", Math.pow(1024, 2));
        toBytes.put("Gigabytes (GB)", Math.pow(1024, 3));
        toBytes.put("Terabytes (TB)", Math.pow(1024, 4));
        return value * toBytes.get(from) / toBytes.get(to);
    }
}