package com.kalkulator.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public class MainActivity extends Activity {
    // Tab Views
    private Button btnTabCalc;
    private Button btnTabConv;
    private LinearLayout calcContainer;
    private LinearLayout convContainer;

    // Calculator State
    private TextView tvHistory;
    private TextView tvDisplay;
    private String currentInput = "0";
    private BigDecimal firstOperand = null;
    private String pendingOp = "";
    private boolean resetOnNextDigit = false;

    // Converter State
    private Button btnCategory;
    private Button btnFromUnit;
    private Button btnToUnit;
    private TextView tvConvInput;
    private TextView tvConvOutput;
    private String convInput = "1";
    private int categoryIndex = 0;
    private int fromUnitIndex = 2; // Meter
    private int toUnitIndex = 1;   // Sentimeter

    private final String[] categories = {
            "Panjang",
            "Luas",
            "Suhu",
            "Volume",
            "Berat / Massa",
            "Waktu",
            "Kecepatan",
            "Data Digital"
    };

    private final String[][] unitNames = {
            // 0: Panjang
            {"Milimeter (mm)", "Sentimeter (cm)", "Meter (m)", "Kilometer (km)", "Inci (in)", "Kaki (ft)", "Yard (yd)", "Mil (mi)"},
            // 1: Luas
            {"Sentimeter persegi (cm²)", "Meter persegi (m²)", "Are", "Hektar (ha)", "Kilometer persegi (km²)", "Kaki persegi (ft²)", "Ekar (acre)"},
            // 2: Suhu
            {"Celsius (°C)", "Fahrenheit (°F)", "Kelvin (K)", "Reamur (°Re)"},
            // 3: Volume
            {"Mililiter (mL / cc)", "Liter (L)", "Meter kubik (m³)", "Galon US (gal)", "Cangkir (cup)"},
            // 4: Berat / Massa
            {"Miligram (mg)", "Gram (g)", "Ons (hg)", "Kilogram (kg)", "Kuintal (kw)", "Ton (t)", "Pon (lb)"},
            // 5: Waktu
            {"Detik (dtk)", "Menit (mnt)", "Jam", "Hari", "Minggu", "Tahun (365 hr)"},
            // 6: Kecepatan
            {"Meter/detik (m/s)", "Kilometer/jam (km/h)", "Mil/jam (mph)", "Knot (kn)"},
            // 7: Data Digital
            {"Byte (B)", "Kilobyte (KB)", "Megabyte (MB)", "Gigabyte (GB)", "Terabyte (TB)"}
    };

    // Faktor konversi ke satuan dasar masing-masing kategori (kecuali Suhu)
    private final double[][] unitFactors = {
            // 0: Panjang -> base: Meter
            {0.001, 0.01, 1.0, 1000.0, 0.0254, 0.3048, 0.9144, 1609.344},
            // 1: Luas -> base: Meter persegi
            {0.0001, 1.0, 100.0, 10000.0, 1000000.0, 0.09290304, 4046.8564224},
            // 2: Suhu -> dihitung dengan rumus khusus
            {1.0, 1.0, 1.0, 1.0},
            // 3: Volume -> base: Liter
            {0.001, 1.0, 1000.0, 3.785411784, 0.24},
            // 4: Berat -> base: Gram
            {0.001, 1.0, 100.0, 1000.0, 100000.0, 1000000.0, 453.59237},
            // 5: Waktu -> base: Detik
            {1.0, 60.0, 3600.0, 86400.0, 604800.0, 31536000.0},
            // 6: Kecepatan -> base: m/s
            {1.0, 1000.0 / 3600.0, 0.44704, 0.5144444444444445},
            // 7: Data Digital -> base: Byte
            {1.0, 1024.0, 1048576.0, 1073741824.0, 1099511627776.0}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#121212"));
        int pad = dp(12);
        root.setPadding(pad, pad, pad, pad);

        // Bar Navigasi Tab Atas
        LinearLayout tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tabBarParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tabBarParams.setMargins(0, 0, 0, dp(10));
        tabBar.setLayoutParams(tabBarParams);

        btnTabCalc = createTabButton("Kalkulator", true);
        btnTabConv = createTabButton("Konversi Satuan", false);

        btnTabCalc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(true);
            }
        });
        btnTabConv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(false);
            }
        });

        tabBar.addView(btnTabCalc);
        tabBar.addView(btnTabConv);
        root.addView(tabBar);

        // Kontainer Kalkulator & Kontainer Konversi
        calcContainer = buildCalculatorUI();
        convContainer = buildConverterUI();
        convContainer.setVisibility(View.GONE);

        root.addView(calcContainer);
        root.addView(convContainer);

        setContentView(root);
        updateConverterLabels();
        recalculateConversion();
    }

    private Button createTabButton(String text, boolean active) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setAllCaps(false);
        styleTabButton(btn, active);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, dp(42), 1f);
        int m = dp(4);
        params.setMargins(m, 0, m, 0);
        btn.setLayoutParams(params);
        return btn;
    }

    private void styleTabButton(Button btn, boolean active) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(12));
        shape.setColor(Color.parseColor(active ? "#FF9800" : "#242424"));
        btn.setBackground(shape);
        btn.setTextColor(active ? Color.BLACK : Color.WHITE);
    }

    private void switchTab(boolean showCalc) {
        styleTabButton(btnTabCalc, showCalc);
        styleTabButton(btnTabConv, !showCalc);
        calcContainer.setVisibility(showCalc ? View.VISIBLE : View.GONE);
        convContainer.setVisibility(showCalc ? View.GONE : View.VISIBLE);
    }

    // ==================== UI & LOGIKA KALKULATOR ====================
    private LinearLayout buildCalculatorUI() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout displayBox = new LinearLayout(this);
        displayBox.setOrientation(LinearLayout.VERTICAL);
        displayBox.setGravity(Gravity.BOTTOM | Gravity.END);
        LinearLayout.LayoutParams displayParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 2.1f);
        displayParams.setMargins(0, 0, 0, dp(10));
        displayBox.setLayoutParams(displayParams);

        tvHistory = new TextView(this);
        tvHistory.setText("");
        tvHistory.setTextColor(Color.parseColor("#888888"));
        tvHistory.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        tvHistory.setGravity(Gravity.END);
        tvHistory.setSingleLine(true);

        tvDisplay = new TextView(this);
        tvDisplay.setText("0");
        tvDisplay.setTextColor(Color.WHITE);
        tvDisplay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 46);
        tvDisplay.setTypeface(Typeface.DEFAULT_BOLD);
        tvDisplay.setGravity(Gravity.END);
        tvDisplay.setSingleLine(true);

        displayBox.addView(tvHistory);
        displayBox.addView(tvDisplay);
        container.addView(displayBox);

        String[][] rows = {
                {"C", "⌫", "%", "÷"},
                {"7", "8", "9", "×"},
                {"4", "5", "6", "-"},
                {"1", "2", "3", "+"},
                {"±", "0", ".", "="}
        };

        for (String[] row : rows) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

            for (final String label : row) {
                Button btn = new Button(this);
                btn.setText(label);
                btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23);
                btn.setAllCaps(false);

                int bgColor = Color.parseColor("#242424");
                int txtColor = Color.WHITE;
                if (label.equals("C") || label.equals("⌫") || label.equals("%")) {
                    bgColor = Color.parseColor("#383838");
                    txtColor = Color.parseColor("#FF8A65");
                } else if (label.equals("÷") || label.equals("×") || label.equals("-") || label.equals("+")) {
                    bgColor = Color.parseColor("#FF9800");
                } else if (label.equals("=")) {
                    bgColor = Color.parseColor("#2E7D32");
                }

                GradientDrawable shape = new GradientDrawable();
                shape.setCornerRadius(dp(16));
                shape.setColor(bgColor);
                btn.setBackground(shape);
                btn.setTextColor(txtColor);

                LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                int m = dp(4);
                btnParams.setMargins(m, m, m, m);
                btn.setLayoutParams(btnParams);

                btn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        onCalcButtonPress(label);
                    }
                });
                rowLayout.addView(btn);
            }
            container.addView(rowLayout);
        }
        return container;
    }

    private void onCalcButtonPress(String key) {
        if (currentInput.equals("Error") && !key.equals("C")) {
            currentInput = "0";
        }

        switch (key) {
            case "C":
                currentInput = "0";
                firstOperand = null;
                pendingOp = "";
                resetOnNextDigit = false;
                tvHistory.setText("");
                break;
            case "⌫":
                if (resetOnNextDigit) return;
                if (currentInput.length() > 1) {
                    currentInput = currentInput.substring(0, currentInput.length() - 1);
                    if (currentInput.equals("-")) currentInput = "0";
                } else {
                    currentInput = "0";
                }
                break;
            case "±":
                if (!currentInput.equals("0") && !currentInput.equals("Error")) {
                    if (currentInput.startsWith("-")) {
                        currentInput = currentInput.substring(1);
                    } else {
                        currentInput = "-" + currentInput;
                    }
                }
                break;
            case "%":
                try {
                    BigDecimal val = new BigDecimal(currentInput);
                    val = val.divide(new BigDecimal("100"), 10, RoundingMode.HALF_UP);
                    currentInput = formatBigDecimal(val);
                    resetOnNextDigit = true;
                } catch (Exception e) {
                    currentInput = "Error";
                }
                break;
            case ".":
                if (resetOnNextDigit) {
                    currentInput = "0.";
                    resetOnNextDigit = false;
                } else if (!currentInput.contains(".")) {
                    currentInput += ".";
                }
                break;
            case "÷":
            case "×":
            case "-":
            case "+":
                handleOperator(key);
                break;
            case "=":
                calculateResult();
                break;
            default:
                if (resetOnNextDigit) {
                    currentInput = key;
                    resetOnNextDigit = false;
                } else if (currentInput.equals("0")) {
                    currentInput = key;
                } else if (currentInput.length() < 15) {
                    currentInput += key;
                }
                break;
        }
        tvDisplay.setText(currentInput);
    }

    private void handleOperator(String op) {
        try {
            if (firstOperand != null && !pendingOp.isEmpty() && !resetOnNextDigit) {
                calculateResult();
                if (currentInput.equals("Error")) return;
            }
            firstOperand = new BigDecimal(currentInput);
            pendingOp = op;
            resetOnNextDigit = true;
            tvHistory.setText(formatBigDecimal(firstOperand) + " " + op);
        } catch (Exception e) {
            currentInput = "Error";
        }
    }

    private void calculateResult() {
        if (firstOperand == null || pendingOp.isEmpty()) return;
        try {
            BigDecimal secondOperand = new BigDecimal(currentInput);
            BigDecimal result;
            switch (pendingOp) {
                case "+":
                    result = firstOperand.add(secondOperand);
                    break;
                case "-":
                    result = firstOperand.subtract(secondOperand);
                    break;
                case "×":
                    result = firstOperand.multiply(secondOperand);
                    break;
                case "÷":
                    if (secondOperand.compareTo(BigDecimal.ZERO) == 0) {
                        currentInput = "Error";
                        firstOperand = null;
                        pendingOp = "";
                        tvHistory.setText("");
                        return;
                    }
                    result = firstOperand.divide(secondOperand, 10, RoundingMode.HALF_UP);
                    break;
                default:
                    return;
            }
            tvHistory.setText(formatBigDecimal(firstOperand) + " " + pendingOp + " " + formatBigDecimal(secondOperand) + " =");
            currentInput = formatBigDecimal(result);
            firstOperand = null;
            pendingOp = "";
            resetOnNextDigit = true;
        } catch (Exception e) {
            currentInput = "Error";
            firstOperand = null;
            pendingOp = "";
        }
    }

    // ==================== UI & LOGIKA KONVERSI SATUAN ====================
    private LinearLayout buildConverterUI() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Tombol Pilih Kategori
        btnCategory = new Button(this);
        btnCategory.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        btnCategory.setTypeface(Typeface.DEFAULT_BOLD);
        btnCategory.setAllCaps(false);
        btnCategory.setTextColor(Color.parseColor("#FFB74D"));
        GradientDrawable catBg = new GradientDrawable();
        catBg.setCornerRadius(dp(12));
        catBg.setColor(Color.parseColor("#262626"));
        btnCategory.setBackground(catBg);
        LinearLayout.LayoutParams catParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        catParams.setMargins(0, 0, 0, dp(8));
        btnCategory.setLayoutParams(catParams);
        btnCategory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCategoryDialog();
            }
        });
        container.addView(btnCategory);

        // Kartu Input ("Dari")
        LinearLayout fromCard = createUnitCard("#1E1E1E");
        btnFromUnit = createUnitSelectButton();
        btnFromUnit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showUnitDialog(true);
            }
        });
        tvConvInput = new TextView(this);
        tvConvInput.setText("1");
        tvConvInput.setTextColor(Color.WHITE);
        tvConvInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        tvConvInput.setTypeface(Typeface.DEFAULT_BOLD);
        tvConvInput.setGravity(Gravity.END);
        tvConvInput.setSingleLine(true);

        fromCard.addView(btnFromUnit);
        fromCard.addView(tvConvInput);
        container.addView(fromCard);

        // Tombol Tukar Satuan
        Button btnSwap = new Button(this);
        btnSwap.setText("⇄  Tukar Satuan");
        btnSwap.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btnSwap.setAllCaps(false);
        btnSwap.setTextColor(Color.WHITE);
        GradientDrawable swapBg = new GradientDrawable();
        swapBg.setCornerRadius(dp(10));
        swapBg.setColor(Color.parseColor("#333333"));
        btnSwap.setBackground(swapBg);
        LinearLayout.LayoutParams swapParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(36));
        swapParams.setMargins(0, dp(4), 0, dp(4));
        btnSwap.setLayoutParams(swapParams);
        btnSwap.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int temp = fromUnitIndex;
                fromUnitIndex = toUnitIndex;
                toUnitIndex = temp;
                updateConverterLabels();
                recalculateConversion();
            }
        });
        container.addView(btnSwap);

        // Kartu Hasil ("Ke")
        LinearLayout toCard = createUnitCard("#1E1E1E");
        btnToUnit = createUnitSelectButton();
        btnToUnit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showUnitDialog(false);
            }
        });
        tvConvOutput = new TextView(this);
        tvConvOutput.setText("100");
        tvConvOutput.setTextColor(Color.parseColor("#66BB6A"));
        tvConvOutput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        tvConvOutput.setTypeface(Typeface.DEFAULT_BOLD);
        tvConvOutput.setGravity(Gravity.END);
        tvConvOutput.setSingleLine(true);

        toCard.addView(btnToUnit);
        toCard.addView(tvConvOutput);
        LinearLayout.LayoutParams toCardParams = (LinearLayout.LayoutParams) toCard.getLayoutParams();
        toCardParams.setMargins(0, 0, 0, dp(8));
        container.addView(toCard);

        // Keypad Angka Konverter
        String[][] convRows = {
                {"7", "8", "9", "⌫"},
                {"4", "5", "6", "C"},
                {"1", "2", "3", "±"},
                {"00", "0", ".", "Salin"}
        };

        for (String[] row : convRows) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

            for (final String label : row) {
                Button btn = new Button(this);
                btn.setText(label);
                btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, label.equals("Salin") ? 16 : 21);
                btn.setAllCaps(false);

                int bgColor = Color.parseColor("#242424");
                int txtColor = Color.WHITE;
                if (label.equals("C") || label.equals("⌫") || label.equals("±")) {
                    bgColor = Color.parseColor("#383838");
                    txtColor = Color.parseColor("#FF8A65");
                } else if (label.equals("Salin")) {
                    bgColor = Color.parseColor("#2E7D32");
                }

                GradientDrawable shape = new GradientDrawable();
                shape.setCornerRadius(dp(14));
                shape.setColor(bgColor);
                btn.setBackground(shape);
                btn.setTextColor(txtColor);

                LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                int m = dp(4);
                btnParams.setMargins(m, m, m, m);
                btn.setLayoutParams(btnParams);

                btn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        onConvButtonPress(label);
                    }
                });
                rowLayout.addView(btn);
            }
            container.addView(rowLayout);
        }

        return container;
    }

    private LinearLayout createUnitCard(String hexColor) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = dp(10);
        card.setPadding(p, dp(6), p, dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        bg.setColor(Color.parseColor(hexColor));
        card.setBackground(bg);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private Button createUnitSelectButton() {
        Button btn = new Button(this);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btn.setAllCaps(false);
        btn.setTextColor(Color.parseColor("#BBBBBB"));
        btn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        btn.setBackgroundColor(Color.TRANSPARENT);
        btn.setPadding(0, 0, 0, 0);
        btn.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(32)));
        return btn;
    }

    private void showCategoryDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Pilih Kategori Satuan");
        builder.setItems(categories, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                categoryIndex = which;
                fromUnitIndex = 0;
                toUnitIndex = unitNames[which].length > 1 ? 1 : 0;
                updateConverterLabels();
                recalculateConversion();
            }
        });
        builder.show();
    }

    private void showUnitDialog(final boolean isFrom) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(isFrom ? "Konversi Dari Satuan:" : "Konversi Ke Satuan:");
        builder.setItems(unitNames[categoryIndex], new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (isFrom) {
                    fromUnitIndex = which;
                } else {
                    toUnitIndex = which;
                }
                updateConverterLabels();
                recalculateConversion();
            }
        });
        builder.show();
    }

    private void updateConverterLabels() {
        btnCategory.setText("Kategori: " + categories[categoryIndex] + "  ▼");
        btnFromUnit.setText("Dari: " + unitNames[categoryIndex][fromUnitIndex] + "  ▼");
        btnToUnit.setText("Ke: " + unitNames[categoryIndex][toUnitIndex] + "  ▼");
    }

    private void onConvButtonPress(String key) {
        switch (key) {
            case "C":
                convInput = "0";
                break;
            case "⌫":
                if (convInput.length() > 1) {
                    convInput = convInput.substring(0, convInput.length() - 1);
                    if (convInput.equals("-")) convInput = "0";
                } else {
                    convInput = "0";
                }
                break;
            case "±":
                if (!convInput.equals("0")) {
                    if (convInput.startsWith("-")) {
                        convInput = convInput.substring(1);
                    } else {
                        convInput = "-" + convInput;
                    }
                }
                break;
            case ".":
                if (!convInput.contains(".")) {
                    convInput += ".";
                }
                break;
            case "Salin":
                String resultText = tvConvOutput.getText().toString();
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    ClipData clip = ClipData.newPlainText("Hasil Konversi", resultText);
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(this, "Hasil disalin: " + resultText, Toast.LENGTH_SHORT).show();
                }
                return;
            default:
                if (convInput.equals("0")) {
                    convInput = key.equals("00") ? "0" : key;
                } else if (convInput.length() < 15) {
                    convInput += key;
                }
                break;
        }
        tvConvInput.setText(convInput);
        recalculateConversion();
    }

    private void recalculateConversion() {
        try {
            double val = Double.parseDouble(convInput);
            double outputVal;

            if (categoryIndex == 2) {
                // Kategori Suhu (Celsius, Fahrenheit, Kelvin, Reamur)
                double celsius;
                switch (fromUnitIndex) {
                    case 1: // Fahrenheit -> Celsius
                        celsius = (val - 32.0) * 5.0 / 9.0;
                        break;
                    case 2: // Kelvin -> Celsius
                        celsius = val - 273.15;
                        break;
                    case 3: // Reamur -> Celsius
                        celsius = val * 5.0 / 4.0;
                        break;
                    default: // Celsius
                        celsius = val;
                        break;
                }

                switch (toUnitIndex) {
                    case 1: // Celsius -> Fahrenheit
                        outputVal = (celsius * 9.0 / 5.0) + 32.0;
                        break;
                    case 2: // Celsius -> Kelvin
                        outputVal = celsius + 273.15;
                        break;
                    case 3: // Celsius -> Reamur
                        outputVal = celsius * 4.0 / 5.0;
                        break;
                    default: // Celsius
                        outputVal = celsius;
                        break;
                }
            } else {
                // Konversi Linear berbasis faktor satuan dasar
                double baseValue = val * unitFactors[categoryIndex][fromUnitIndex];
                outputVal = baseValue / unitFactors[categoryIndex][toUnitIndex];
            }

            tvConvOutput.setText(formatDouble(outputVal));
        } catch (Exception e) {
            tvConvOutput.setText("Error");
        }
    }

    private String formatBigDecimal(BigDecimal num) {
        BigDecimal cleaned = num.stripTrailingZeros();
        if (cleaned.compareTo(BigDecimal.ZERO) == 0) return "0";
        return cleaned.toPlainString();
    }

    private String formatDouble(double val) {
        if (Double.isNaN(val) || Double.isInfinite(val)) return "Error";
        if (Math.abs(val) < 1e-12) return "0";
        if (Math.abs(val) >= 1e12 || (Math.abs(val) > 0 && Math.abs(val) < 1e-6)) {
            return String.format(Locale.US, "%.6G", val);
        }
        BigDecimal bd = BigDecimal.valueOf(val).setScale(8, RoundingMode.HALF_UP).stripTrailingZeros();
        if (bd.compareTo(BigDecimal.ZERO) == 0) return "0";
        return bd.toPlainString();
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
                                  }
