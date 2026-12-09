package com.lab.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public abstract class BasePage {
    protected final WebDriver driver;
    protected final WebDriverWait wait;

    private static final String LOWER = "'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz'";
    private static final String LABEL = "translate(normalize-space(@aria-label)," + LOWER + ")";
    private static final String TITLE = "//*[normalize-space(.)='Sign in, save money' and not(*[normalize-space(.)='Sign in, save money'])]";
    // Never search for arbitrary icon buttons outside the actual Genius dialog.
    private static final By GENIUS_ROOT = By.xpath(TITLE + "/ancestor-or-self::*[@role='dialog' or @aria-modal='true' or @data-bui-trap-root][1]");
    private static final By SIGN_IN_CLOSE = By.xpath("//button[contains(" + LABEL + ",'dismiss sign-in') or contains(" + LABEL + ",'dismiss sign in') or contains(" + LABEL + ",'close sign-in') or contains(" + LABEL + ",'close sign in')]");
    private static final By DIALOG_CLOSE = By.xpath(".//button[not(@disabled) and (" +
        "contains(" + LABEL + ",'close') or contains(" + LABEL + ",'dismiss') or " +
        "contains(translate(@title," + LOWER + "),'close') or " +
        "@data-testid='modal-close-button' or @data-testid='close-button' or " +
        "normalize-space(.)='×' or normalize-space(.)='✕')]");
    private static final By ICON_CLOSE = By.xpath(".//button[not(@disabled) and normalize-space(.)='' and .//*[local-name()='svg']]");
    private static final By COOKIE_DIALOG = By.xpath("//*[@role='dialog' and @aria-label='Manage cookie settings'] | //*[@role='region' and @aria-label='Cookie banner']");
    private static final By COOKIE_REJECT = By.xpath("//*[@role='dialog' and @aria-label='Manage cookie settings']//button[normalize-space(.)='Decline' or normalize-space(.)='Reject all' or normalize-space(.)='Reject all cookies'] | //*[@role='region' and @aria-label='Cookie banner']//button[normalize-space(.)='Decline' or normalize-space(.)='Reject all' or normalize-space(.)='Reject all cookies'] | //button[@data-testid='cookie-banner-reject']");

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(25));
    }

    private boolean isVisible(WebElement e) {
        try { return e.isDisplayed(); }
        catch (StaleElementReferenceException ex) { return false; }
    }

    protected List<WebElement> visible(By by) {
        return driver.findElements(by).stream().filter(this::isVisible).toList();
    }

    protected WebElement find(By by) {
        return wait.withMessage("Visible element: " + by).until(d -> visible(by).stream().findFirst().orElse(null));
    }

    private boolean clickFirst(List<WebElement> candidates, String description) {
        for (WebElement e : candidates) {
            try {
                if (e.isEnabled()) {
                    e.click();
                    System.out.println("Clicked optional UI control: " + description);
                    return true;
                }
            } catch (StaleElementReferenceException | ElementNotInteractableException ignored) { }
        }
        return false;
    }

    private boolean geniusDialogVisible() {
        // The same heading also exists in an ordinary inline promotional banner.
        // Only a modal root or the specific sign-in dismiss control blocks input.
        return !visible(GENIUS_ROOT).isEmpty() || !visible(SIGN_IN_CLOSE).isEmpty();
    }

    protected boolean dismissOptionalDialogs() {
        // A cookie banner can appear after closing Genius, or before it.
        // Decline optional cookies using the site's normal user-facing control.
        if (clickFirst(visible(COOKIE_REJECT), "cookie banner Decline")) return true;

        if (!geniusDialogVisible()) return false;
        if (clickFirst(visible(SIGN_IN_CLOSE), "Genius sign-in close")) return true;
        for (WebElement root : visible(GENIUS_ROOT)) {
            try {
                List<WebElement> labeled = root.findElements(DIALOG_CLOSE).stream().filter(this::isVisible).toList();
                if (labeled.size() == 1 && clickFirst(labeled, "Genius dialog close")) return true;
                List<WebElement> icons = root.findElements(ICON_CLOSE).stream().filter(this::isVisible).toList();
                if (icons.size() == 1 && clickFirst(icons, "Genius dialog unique icon")) return true;
            } catch (StaleElementReferenceException ignored) { }
        }
        // Do not send Escape globally: it can clear the destination or close the calendar.
        return false;
    }

    protected void interact(By by, Consumer<WebElement> action) {
        AtomicReference<String> lastProblem = new AtomicReference<>("No visible, enabled element");
        try {
            wait.withMessage("Interact with: " + by).until(d -> {
                if (dismissOptionalDialogs()) return false;
                // A visible DOM container need not block the target. A native click
                // detects actual interception; no global gate on promotional text.
                for (WebElement e : visible(by)) {
                    try {
                        if (e.isEnabled()) { action.accept(e); return true; }
                    } catch (StaleElementReferenceException | ElementNotInteractableException ex) {
                        lastProblem.set(ex.getClass().getSimpleName() + ": " + ex.getMessage());
                    }
                }
                return false;
            });
        } catch (TimeoutException ex) {
            System.err.println("LAST INTERACTION PROBLEM for " + by + ": " + lastProblem.get());
            throw ex;
        }
    }

    protected void click(By by) { interact(by, WebElement::click); }

    protected void type(By by, String text) {
        interact(by, e -> { e.click(); e.clear(); e.sendKeys(text); });
    }
}
