
package com.sakhi.ai;

import android.app.Activity;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.RecognitionListener;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Intent;
import android.text.InputType;

import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.net.URL;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private final String API_URL =
        "https://sakhi-ai-brain.jugnulive3.workers.dev/";

    private LinearLayout chatLayout;
    private EditText messageInput;
    private TextToSpeech tts;
    private SpeechRecognizer speechRecognizer;
    private ExecutorService executor;

    private final int AUDIO_PERMISSION = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        executor = Executors.newSingleThreadExecutor();

        getWindow().setStatusBarColor(Color.rgb(4, 12, 30));
        getWindow().setNavigationBarColor(Color.rgb(4, 12, 30));

        buildScreen();
        setupVoice();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(radius);
        return bg;
    }

    private void buildScreen() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18, 18, 18, 12);
        root.setBackgroundColor(Color.rgb(4, 12, 30));

        TextView title = new TextView(this);
        title.setText("✦ SAKHI AI ✦");
        title.setTextColor(Color.rgb(90, 190, 255));
        title.setTextSize(27);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView status = new TextView(this);
        status.setText("Your Personal AI Companion");
        status.setTextColor(Color.LTGRAY);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 5, 0, 20);
        root.addView(status);

        ScrollView scroll = new ScrollView(this);
        chatLayout = new LinearLayout(this);
        chatLayout.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(chatLayout);

        root.addView(scroll, new LinearLayout.LayoutParams(
            -1, 0, 1
        ));

        addMessage("नमस्ते! मैं सखी हूँ। ❤️\nबताइए, मैं आपकी क्या मदद करूँ?",
            false);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);

        messageInput = new EditText(this);
        messageInput.setHint("सखी से कुछ पूछिए...");
        messageInput.setHintTextColor(Color.GRAY);
        messageInput.setTextColor(Color.WHITE);
        messageInput.setTextSize(15);
        messageInput.setSingleLine(false);
        messageInput.setInputType(InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        messageInput.setPadding(12, 10, 12, 10);
        messageInput.setBackground(shape(Color.rgb(20, 35, 60), 20));

        bottom.addView(messageInput, new LinearLayout.LayoutParams(
            0, -2, 1
        ));

        Button mic = new Button(this);
        mic.setText("🎙");
        bottom.addView(mic);

        Button send = new Button(this);
        send.setText("SEND");
        bottom.addView(send);

        root.addView(bottom);
        setContentView(root);

        send.setOnClickListener(v -> {
            String msg = messageInput.getText().toString().trim();
            if (!msg.isEmpty()) {
                messageInput.setText("");
                askSakhi(msg);
            }
        });

        mic.setOnClickListener(v -> startListening());
    }

    private void addMessage(String message, boolean user) {
        TextView bubble = new TextView(this);
        bubble.setText(message);
        bubble.setTextSize(16);
        bubble.setTextColor(Color.WHITE);
        bubble.setPadding(14, 12, 14, 12);
        bubble.setBackground(shape(
            user ? Color.rgb(20, 75, 130) : Color.rgb(20, 35, 60),
            18
        ));

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-2, -2);
        params.setMargins(0, 8, 0, 8);
        params.gravity = user ? Gravity.RIGHT : Gravity.LEFT;

        chatLayout.addView(bubble, params);
    }

    private void askSakhi(String message) {
        addMessage("आप: " + message, true);
        addMessage("सखी सोच रही है...", false);

        executor.execute(() -> {
            String answer = "";

            try {
                URL url = new URL(API_URL);
                HttpURLConnection connection =
                    (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setRequestProperty(
                    "Content-Type", "application/json"
                );
                connection.setDoOutput(true);
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(30000);

                JSONObject data = new JSONObject();
                data.put("message", message);

                OutputStream output = connection.getOutputStream();
                output.write(data.toString().getBytes("UTF-8"));
                output.close();

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                        connection.getInputStream(), "UTF-8"
                    )
                );

                StringBuilder response = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }

                reader.close();

                JSONObject result =
                    new JSONObject(response.toString());

                answer = result.optString(
                    "reply", "मुझे जवाब नहीं मिल पाया।"
                );

                connection.disconnect();

            } catch (Exception e) {
                answer = "माफ़ कीजिए, कनेक्शन में परेशानी हुई। कृपया दोबारा कोशिश करें।";
            }

            final String finalAnswer = answer;

            runOnUiThread(() -> {
                addMessage("सखी: " + finalAnswer, false);
                speak(finalAnswer);
            });
        });
    }

    private void setupVoice() {
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("hi", "IN"));
            }
        });

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.RECORD_AUDIO},
                AUDIO_PERMISSION
            );
        }

        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);

            speechRecognizer.setRecognitionListener(
                new RecognitionListener() {
                    public void onReadyForSpeech(Bundle b) {}
                    public void onBeginningOfSpeech() {}
                    public void onRmsChanged(float r) {}
                    public void onBufferReceived(byte[] b) {}
                    public void onEndOfSpeech() {}

                    public void onError(int error) {
                        runOnUiThread(() ->
                            Toast.makeText(
                                MainActivity.this,
                                "आवाज़ समझने में परेशानी हुई।",
                                Toast.LENGTH_SHORT
                            ).show()
                        );
                    }

                    public void onResults(Bundle results) {
                        ArrayList<String> words =
                            results.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION
                            );

                        if (words != null && !words.isEmpty()) {
                            messageInput.setText(words.get(0));
                            askSakhi(words.get(0));
                        }
                    }

                    public void onPartialResults(Bundle b) {}
                    public void onEvent(int a, Bundle b) {}
                }
            );
        }
    }

    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.RECORD_AUDIO},
                AUDIO_PERMISSION
            );
            return;
        }

        if (speechRecognizer == null) {
            Toast.makeText(this,
                "Voice recognition उपलब्ध नहीं है।",
                Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        );
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );
        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE, "hi-IN"
        );

        speechRecognizer.startListening(intent);
    }

    private void speak(String message) {
        if (tts != null) {
            tts.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "SAKHI_REPLY"
            );
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }

        if (tts != null) {
            tts.shutdown();
        }

        if (executor != null) {
            executor.shutdown();
        }
    }
}
