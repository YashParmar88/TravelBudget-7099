package com.travelbudget.app.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.travelbudget.app.R;

/**
 * TravelBudget - Offline Help & FAQ Screen
 * @author Yash Parmar
 */
public class HelpFaqActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT)
        );

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(ContextCompat.getColor(this, R.color.bg_dark));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(root);
        setContentView(scroll);

        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            root.setPadding(bars.left + dp(18), bars.top + dp(18),
                    bars.right + dp(18), bars.bottom + dp(18));
            return insets;
        });

        RelativeLayout header = new RelativeLayout(this);
        header.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

        ImageButton back = new ImageButton(this);
        back.setLayoutParams(new RelativeLayout.LayoutParams(dp(48), dp(48)));
        back.setBackgroundResource(R.drawable.bg_circle_button);
        back.setPadding(dp(12), dp(12), dp(12), dp(12));
        back.setImageResource(R.drawable.ic_back);
        back.setOnClickListener(v -> finish());

        TextView title = new TextView(this);
        title.setText("Help & FAQ");
        title.setTextSize(20f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        RelativeLayout.LayoutParams tLp = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.addRule(RelativeLayout.CENTER_IN_PARENT);
        title.setLayoutParams(tLp);

        header.addView(back);
        header.addView(title);
        root.addView(header);

        addFaq(root, "Is my data stored online?",
                "No. TravelBudget is 100% offline. All trips, bills, and PIN hashes stay locally in SQLite on your phone.");
        addFaq(root, "How does group splitting work?",
                "Every expense tracks who paid and which members participated. You can split Equally, with Custom shares, or mark it Personal.");
        addFaq(root, "What if I forget my PIN?",
                "Tap 'Forgot PIN?' on the lock screen to verify using your phone's screen lock or fingerprint and set a new PIN offline.");
        addFaq(root, "How do I move data to a new phone?",
                "Use Settings → Backup & restore to save a single backup file, transfer it to your new phone, and tap Restore.");
    }

    private void addFaq(LinearLayout parent, String q, String a) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        card.setLayoutParams(lp);

        TextView tvQ = new TextView(this);
        tvQ.setText(q);
        tvQ.setTextSize(15f);
        tvQ.setTypeface(null, android.graphics.Typeface.BOLD);
        tvQ.setTextColor(ContextCompat.getColor(this, R.color.accent));

        TextView tvA = new TextView(this);
        tvA.setText(a);
        tvA.setTextSize(13f);
        tvA.setPadding(0, dp(6), 0, 0);
        tvA.setTextColor(ContextCompat.getColor(this, R.color.text_muted));

        card.addView(tvQ);
        card.addView(tvA);
        parent.addView(card);
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}