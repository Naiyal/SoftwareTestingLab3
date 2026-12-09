package com.lab.pages;

import org.openqa.selenium.*;
import java.time.LocalDate;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

public class ResultsPage extends BasePage {
    private static final By HEADING = By.xpath("//h1");
    // Real hotel links, not arbitrary headings or marketing cards.
    private static final By HOTEL_LINKS = By.xpath(
        "//*[@data-testid='property-card']//a[contains(@href,'/hotel/') and (.//*[@data-testid='title'] or @data-testid='title-link' or @data-testid='titleLink')]" +
        " | //*[@data-testid='card']//a[contains(@href,'/hotel/') and (@data-testid='titleLink' or @data-testid='title-link') and .//h3]");
    private static final By TITLE = By.xpath(".//h3 | .//*[@data-testid='title']");
    public ResultsPage(WebDriver driver) { super(driver); }
    public String heading() { return find(HEADING).getText(); }
    public boolean cityLanding() { return driver.getCurrentUrl().contains("/city/"); }
    public void awaitSearchResponse(String city) {
        wait.withMessage("Search results or city landing for " + city).until(d -> {
            dismissOptionalDialogs();
            String url = d.getCurrentUrl();
            boolean resultRoute = url.contains("/searchresults") || url.contains("/city/");
            return resultRoute && visible(HEADING).stream().anyMatch(e -> {
                try { return e.getText().contains(city); }
                catch (StaleElementReferenceException ex) { return false; }
            });
        });
        System.out.println("SEARCH RESPONSE: " + driver.getCurrentUrl().split("[?]", 2)[0]);
    }
    public boolean datesRetained(LocalDate start, LocalDate end) {
        String url = driver.getCurrentUrl();
        return (url.contains("checkin=" + start) && url.contains("checkout=" + end))
            || new HomePage(driver).hasDates(start, end);
    }
    public int propertyCount() { find(HOTEL_LINKS); return visible(HOTEL_LINKS).size(); }
    public String openFirstProperty() {
        AtomicReference<String> selectedName = new AtomicReference<>();
        Set<String> before = driver.getWindowHandles();
        String oldUrl = driver.getCurrentUrl();
        interact(HOTEL_LINKS, link -> {
            String name = link.findElements(By.xpath(".//h3")).stream().filter(WebElement::isDisplayed)
                .findFirst().orElseGet(() -> link.findElement(TITLE)).getText().strip();
            if (name.isBlank()) throw new IllegalStateException("Property title is empty");
            link.click();
            selectedName.set(name);
        });
        wait.withMessage("Property page navigation").until(d -> d.getWindowHandles().size() > before.size() || !d.getCurrentUrl().equals(oldUrl));
        driver.getWindowHandles().stream().filter(h -> !before.contains(h)).findFirst().ifPresent(h -> driver.switchTo().window(h));
        return selectedName.get();
    }
}
