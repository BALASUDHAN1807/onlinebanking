package com.kdbank.service;

import com.kdbank.config.AppConfig;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Sends the code by SMS (Twilio or Textbelt). The code is shown on screen only when
 * KDBANK_DEMO_MODE is switched on, never as a silent fallback after a failed SMS.
 */
public final class OtpSender {
    private static final Logger LOG = Logger.getLogger(OtpSender.class.getName());

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final boolean demo;
    private final String twilioSid;
    private final String twilioAuth;
    private final String twilioFrom;
    private final String textbeltKey;

    public OtpSender(AppConfig config) {
        demo = config.isOn("KDBANK_DEMO_MODE");
        twilioSid = config.get("TWILIO_SID", null);
        twilioAuth = config.get("TWILIO_AUTH", null);
        twilioFrom = config.get("TWILIO_FROM", null);
        textbeltKey = config.get("TEXTBELT_KEY", null);
        if (demo) LOG.warning("Demo mode is on: login codes are shown on the page. Never use this for real customers.");
    }

    public boolean demo() {
        return demo;
    }

    public void send(String phone, String code) {
        if (demo) return;
        String text = "Your KDBank login code is " + code + ". It works for 5 minutes. Do not share it.";
        boolean sent;
        try {
            if (twilioSid != null && twilioAuth != null && twilioFrom != null) {
                sent = twilio(phone, text);
            } else if (textbeltKey != null) {
                sent = textbelt(phone, text);
            } else {
                LOG.severe("No SMS provider is set. Fill in the TWILIO_ or TEXTBELT_ settings,"
                        + " or set KDBANK_DEMO_MODE=true to try the app on your own computer.");
                sent = false;
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "SMS provider could not be reached", e);
            sent = false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            sent = false;
        }
        if (!sent) throw new BankException("The login code could not be sent. Try again in a few minutes.");
    }

    private boolean twilio(String phone, String text) throws IOException, InterruptedException {
        String basic = Base64.getEncoder().encodeToString((twilioSid + ":" + twilioAuth).getBytes(StandardCharsets.UTF_8));
        HttpRequest request = form("https://api.twilio.com/2010-04-01/Accounts/" + twilioSid + "/Messages.json",
                Map.of("To", "+91" + phone, "From", twilioFrom, "Body", text))
                .header("Authorization", "Basic " + basic).build();
        return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() / 100 == 2;
    }

    private boolean textbelt(String phone, String text) throws IOException, InterruptedException {
        HttpRequest request = form("https://textbelt.com/text",
                Map.of("phone", "+91" + phone, "message", text, "key", textbeltKey)).build();
        String body = http.send(request, HttpResponse.BodyHandlers.ofString()).body();
        return body.replace(" ", "").contains("\"success\":true");
    }

    private static HttpRequest.Builder form(String url, Map<String, String> fields) {
        String body = fields.entrySet().stream()
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body));
    }
}
