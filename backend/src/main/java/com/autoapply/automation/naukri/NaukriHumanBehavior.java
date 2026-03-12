package com.autoapply.automation.naukri;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

@Component
public class NaukriHumanBehavior {

    public void randomPause(int minMs, int maxMs) {
        sleep(ThreadLocalRandom.current().nextInt(minMs, maxMs + 1));
    }

    public void typeSlowly(WebElement element, String value) {
        element.clear();
        for (char c : value.toCharArray()) {
            element.sendKeys(String.valueOf(c));
            randomPause(60, 180);
        }
    }

    public void scrollPage(WebDriver driver, int cycles) {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        for (int i = 0; i < cycles; i++) {
            js.executeScript("window.scrollBy(0, arguments[0])", ThreadLocalRandom.current().nextInt(500, 1100));
            randomPause(700, 1500);
        }
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
