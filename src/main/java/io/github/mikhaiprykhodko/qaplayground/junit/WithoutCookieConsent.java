package io.github.mikhaiprykhodko.qaplayground.junit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * By default every test starts with cookies already accepted, so the banner does not cover the page.
 * Tests of the banner itself switch that off with this annotation ({@code acceptCookies: false} in the
 * TS repo).
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
public @interface WithoutCookieConsent {}
