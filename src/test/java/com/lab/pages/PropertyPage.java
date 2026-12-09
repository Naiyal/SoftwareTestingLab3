package com.lab.pages;
import org.openqa.selenium.*;
import java.util.Locale;

public class PropertyPage extends BasePage {
    private static final By HEADINGS = By.xpath("//h1 | //h2 | //*[@data-testid='property-name']");
    public PropertyPage(WebDriver driver) { super(driver); }
    public boolean showsProperty(String name) {
        String expected = normalize(name);
        if (expected.isBlank()) return false;
        return wait.until(d -> d.getCurrentUrl().contains("/hotel/") && visible(HEADINGS).stream().anyMatch(e -> {
            try { return normalize(e.getText()).contains(expected); }
            catch (StaleElementReferenceException ignored) { return false; }
        }));
    }
    private String normalize(String s) { return s.strip().replaceAll("\\s+"," ").toLowerCase(Locale.ROOT); }
}
