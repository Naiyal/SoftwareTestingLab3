package com.lab.pages;

import org.openqa.selenium.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

public class HomePage extends BasePage {
    public static final String URL = "https://www.booking.com/index.en-gb.html";
    private static final By DESTINATION = By.xpath("//input[@name='ss' or @data-destination='1']");
    private static final By DATES = By.xpath("//button[@data-testid='searchbox-dates-container'] | //button[@data-testid='date-display-field-start']");
    private static final By GUESTS = By.xpath("//button[@data-testid='occupancy-config']");
    private static final By SEARCH = By.xpath("//form[.//input[@name='ss' or @data-destination='1']]//button[@type='submit' and (normalize-space()='Search' or .//*[normalize-space()='Search'])]");
    private static final By DONE = By.xpath("//button[normalize-space()='Done' or .//*[normalize-space()='Done']]");
    private static final By NEXT_MONTH = By.xpath("//button[contains(@aria-label,'Next month') or @data-testid='searchbox-calendar-next']");
    private static final By ADULT_PLUS = By.xpath("//*[normalize-space()='Adults']/ancestor::div[count(.//button)=2][1]//button[last()]");
    private static final By ROOM_PLUS = By.xpath("//*[normalize-space()='Rooms']/ancestor::div[count(.//button)=2][1]//button[last()]");
    private static final By ROOM_MINUS = By.xpath("(//*[normalize-space()='Rooms']/ancestor::div[count(.//button)=2][1]//button)[1]");
    private static final By DESTINATION_ERROR = By.xpath(
        "//*[contains(normalize-space(.),'Please enter a destination to start searching') and not(*[contains(normalize-space(.),'Please enter a destination to start searching')])]" +
        " | //input[(@name='ss' or @data-destination='1') and @aria-invalid='true']");

    public HomePage(WebDriver driver) { super(driver); }
    public void open() { driver.get(URL); find(DESTINATION); dismissOptionalDialogs(); }
    public boolean searchFormVisible() { return find(DESTINATION).isDisplayed() && find(DATES).isDisplayed() && find(GUESTS).isDisplayed() && find(SEARCH).isDisplayed(); }

    public void chooseDestination(String city) {
        By suggestion = By.xpath(
            "//*[@role='option' and contains(normalize-space(.),'"+city+"')]" +
            " | //*[@data-testid='autocomplete-result' and contains(normalize-space(.),'"+city+"')]" +
            " | //li[ancestor::*[@role='listbox'] and contains(normalize-space(.),'"+city+"')]" +
            " | //*[@data-testid='autocomplete-results']//li[contains(normalize-space(.),'"+city+"')]" +
            " | //button[ancestor::*[@role='listbox'] and contains(normalize-space(.),'"+city+"')]");
        // A late consent/sign-in dialog may collapse suggestions or clear text.
        // Retry using a real typed input and a real suggestion click.
        for (int attempt = 1; attempt <= 2; attempt++) {
            type(DESTINATION, city);
            try {
                click(suggestion);
                wait.withMessage("Selected destination: " + city).until(d ->
                    visible(DESTINATION).stream().anyMatch(e -> {
                        try { return e.getDomProperty("value").contains(city)
                            && !"true".equals(e.getDomAttribute("aria-expanded")); }
                        catch (StaleElementReferenceException ex) { return false; }
                    }));
                return;
            } catch (TimeoutException ex) {
                if (attempt == 2) throw ex;
                System.out.println("Retry destination after interrupted autocomplete");
            }
        }
    }
    public String destinationValue() { return find(DESTINATION).getDomProperty("value"); }

    private By date(LocalDate date) { return By.xpath("//*[@data-date='"+date+"' and not(@aria-disabled='true') and not(@disabled)]"); }
    private void pickDate(LocalDate date) {
        for (int i=0; i<3 && visible(date(date)).isEmpty(); i++) {
            click(NEXT_MONTH);
        }
        click(date(date));
    }
    public void chooseDates(LocalDate start, LocalDate end) {
        if (!end.isAfter(start)) throw new IllegalArgumentException("Checkout must follow check-in");
        if (visible(date(start)).isEmpty()) click(DATES);
        find(By.xpath("//*[@data-date]"));
        pickDate(start); pickDate(end);
        datesDisplayed(start, end);
        if ("true".equals(find(DATES).getDomAttribute("aria-expanded"))) {
            click(DATES);
        }
        datesDisplayed(start, end);
    }
    public void closeCalendarIfOpen() {
        By expanded = By.xpath("//button[@data-testid='searchbox-dates-container' and @aria-expanded='true']");
        if (!visible(expanded).isEmpty()) {
            click(expanded);
            wait.withMessage("Calendar closed").until(d -> visible(expanded).isEmpty());
        }
    }
    public boolean hasDates(LocalDate start, LocalDate end) {
        return visible(DATES).stream().anyMatch(e -> {
            try { String text = e.getText();
                return containsDate(text,start) && containsDate(text,end);
            } catch (StaleElementReferenceException ex) { return false; }
        });
    }
    public boolean datesDisplayed(LocalDate start, LocalDate end) {
        return wait.withMessage("Check-in and checkout shown in search form")
            .until(d -> hasDates(start,end));
    }
    private boolean containsDate(String text, LocalDate day) {
        String month = day.format(DateTimeFormatter.ofPattern("MMM",Locale.ENGLISH));
        return Pattern.compile("(?i)(?<!\\d)"+day.getDayOfMonth()+"\\s+"+month+"|"+month+"\\s+"+day.getDayOfMonth()+"(?!\\d)").matcher(text).find();
    }
    private boolean guestPanelOpen() {
        return !visible(By.xpath("//button[@data-testid='occupancy-config' and @aria-expanded='true']")).isEmpty();
    }

    public void addAdult() { incrementOccupancy(ADULT_PLUS, "adults"); }
    public void addRoom() { incrementOccupancy(ROOM_PLUS, "rooms"); }

    private void incrementOccupancy(By plusLocator, String field) {
        String before = guestsText();
        // A late consent or sign-in dialog may close the occupancy popover.
        // Reopen only when it is closed, and click the increment exactly once.
        wait.withMessage("Open occupancy and increment " + field).until(d -> {
            if (dismissOptionalDialogs()) return false;
            try {
                if (!guestPanelOpen()) {
                    for (WebElement button : visible(GUESTS)) {
                        if (button.isEnabled()) { button.click(); break; }
                    }
                    return false;
                }
                for (WebElement plus : visible(plusLocator)) {
                    if (plus.isEnabled()) {
                        plus.click();
                        return true;
                    }
                }
            } catch (StaleElementReferenceException | ElementNotInteractableException ex) {
                return false;
            }
            return false;
        });
        // Do not reopen an already closed popover or increment a second time.
        wait.withMessage("Confirm occupancy selection").until(d -> {
            if (dismissOptionalDialogs()) return false;
            if (!guestPanelOpen()) return true;
            try {
                for (WebElement done : visible(DONE)) {
                    if (done.isEnabled()) { done.click(); return true; }
                }
            } catch (StaleElementReferenceException | ElementNotInteractableException ex) {
                return false;
            }
            return false;
        });
        wait.withMessage("Occupancy updated and popover closed").until(d -> {
            if (dismissOptionalDialogs()) return false;
            return !guestPanelOpen() && visible(GUESTS).stream().anyMatch(e -> {
                try { return !e.getText().equals(before); }
                catch (StaleElementReferenceException ex) { return false; }
            });
        });
        // BookingScenarios asserts the exact expected occupancy.
    }
    // Boundary check: the UI must not allow the number of rooms below one.
    public boolean minimumRoomDecreaseDisabled() {
        String state = wait.withMessage("Room decrement control at minimum occupancy").until(d -> {
            if (dismissOptionalDialogs()) return null;
            try {
                if (!guestPanelOpen()) {
                    for (WebElement button : visible(GUESTS)) {
                        if (button.isEnabled()) { button.click(); break; }
                    }
                    return null;
                }
                for (WebElement minus : visible(ROOM_MINUS)) {
                    boolean disabled = !minus.isEnabled()
                        || "true".equalsIgnoreCase(minus.getDomAttribute("aria-disabled"));
                    return disabled ? "disabled" : "enabled";
                }
            } catch (StaleElementReferenceException | ElementNotInteractableException ex) {
                return null;
            }
            return null;
        });
        return "disabled".equals(state);
    }
    public String guestsText() { return find(GUESTS).getText(); }
    public boolean emptyDestinationRejected() {
        String before = driver.getCurrentUrl();
        click(SEARCH);
        return wait.withMessage("Empty destination rejected with validation feedback").until(d -> {
            dismissOptionalDialogs();
            // A successful submission without a destination is not a pass.
            if (!d.getCurrentUrl().equals(before)) return false;
            return !visible(DESTINATION_ERROR).isEmpty() && visible(DESTINATION).stream().anyMatch(e -> {
                try { return "".equals(e.getDomProperty("value")); }
                catch (StaleElementReferenceException ex) { return false; }
            });
        });
    }
    public ResultsPage search() { click(SEARCH); return new ResultsPage(driver); }
}
