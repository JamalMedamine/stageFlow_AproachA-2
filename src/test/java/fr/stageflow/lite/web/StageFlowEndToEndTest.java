package fr.stageflow.lite.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StageFlowEndToEndTest {
    @Value("${local.server.port}")
    int port;
    private HttpClient client;
    private URI base;

    @BeforeEach
    void loginAsStudent() throws Exception {
        base = URI.create("http://localhost:" + port);
        CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        client = HttpClient.newBuilder().cookieHandler(cookies).build();
        HttpResponse<String> loginPage = get("/login");
        assertEquals(200, loginPage.statusCode());
        String csrf = csrf(loginPage.body());
        HttpResponse<String> login = post("/login", "username=alice&password=StageFlow%212026&_csrf="
                + encode(csrf), "application/x-www-form-urlencoded");
        assertEquals(302, login.statusCode());
    }

    @Test
    void studentCanLogInFindAnOfferAndSubmitApplicationThroughWebPages() throws Exception {
        HttpResponse<String> offersPage = get("/etudiant/offres");
        assertEquals(200, offersPage.statusCode());
        assertTrue(offersPage.body().contains("Développeur Java junior"));
        assertFalse(offersPage.body().contains("Assistant marketing digital"));
        Matcher action = Pattern.compile("action=\"[^\"]*/etudiant/offres/(\\d+)/candidater\"")
                .matcher(offersPage.body());
        assertTrue(action.find(), "The published offer should provide an application form");

        String offerId = action.group(1);
        HttpResponse<String> applied = post("/etudiant/offres/" + offerId + "/candidater",
                "lettre=" + encode("Je souhaite rejoindre votre équipe de développement.")
                        + "&_csrf=" + encode(csrf(offersPage.body())),
                "application/x-www-form-urlencoded");
        assertEquals(302, applied.statusCode());
        HttpResponse<String> applications = get("/etudiant/candidatures");
        assertEquals(200, applications.statusCode());
        assertTrue(applications.body().contains("Je souhaite rejoindre votre équipe de développement."));
        assertTrue(applications.body().contains("Soumise"));
    }

    @Test
    void studentCannotOpenTutorArea() throws Exception {
        HttpResponse<String> forbidden = get("/tuteur/offres");
        assertEquals(403, forbidden.statusCode());
    }

    private HttpResponse<String> get(String path) throws Exception {
        return client.send(HttpRequest.newBuilder(base.resolve(path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body, String contentType) throws Exception {
        return client.send(HttpRequest.newBuilder(base.resolve(path))
                        .header("Content-Type", contentType)
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static String csrf(String html) {
        Matcher matcher = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(html);
        if (!matcher.find()) throw new AssertionError("CSRF token not found in rendered form");
        return matcher.group(1);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
