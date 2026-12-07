package com.kalkulator.app;

import android.app.Activity;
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
import java.math.BigDecimal;
import java.math.RoundingMode;

public class MainActivity extends Activity {
    private TextView tvHistory;
    private TextView tvDisplay;
    private String currentInput = "0";
    private BigDecimal firstOperand = null;
    private String pendingOp = "";
    private boolean resetOnNextDigit = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#121212"));
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout displayBox = new LinearLayout(this);
        displayBox.setOrientation(LinearLayout.VERTICAL);
        displayBox.setGravity(Gravity.BOTTOM | Gravity.END);
        LinearLayout.LayoutParams displayParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 2.2f);
        displayParams.setMargins(0, 0, 0, dp(12));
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
        tvDisplay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 48);
        tvDisplay.setTypeface(Typeface.DEFAULT_BOLD);
        tvDisplay.setGravity(Gravity.END);
        tvDisplay.setSingleLine(true);

        displayBox.addView(tvHistory);
        displayBox.addView(tvDisplay);
        root.addView(displayBox);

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
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
            rowLayout.setLayoutParams(rowParams);

            for (final String label : row) {
                Button btn = new Button(this);
                btn.setText(label);
                btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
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
                int m = dp(5);
                btnParams.setMargins(m, m, m, m);
                btn.setLayoutParams(btnParams);

                btn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        onButtonPress(label);
                    }
                });
                rowLayout.addView(btn);
            }
            root.addView(rowLayout);
        }

        setContentView(root);
    }

    private void onButtonPress(String key) {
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
                    currentInput = formatNumber(val);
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
            tvHistory.setText(formatNumber(firstOperand) + " " + op);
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
            tvHistory.setText(formatNumber(firstOperand) + " " + pendingOp + " " + formatNumber(secondOperand) + " =");
            currentInput = formatNumber(result);
            firstOperand = null;
            pendingOp = "";
            resetOnNextDigit = true;
        } catch (Exception e) {
            currentInput = "Error";
            firstOperand = null;
            pendingOp = "";
        }
    }

    private String formatNumber(BigDecimal num) {
        BigDecimal cleaned = num.stripTrailingZeros();
        if (cleaned.compareTo(BigDecimal.ZERO) == 0) return "0";
        return cleaned.toPlainString();
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
          }
