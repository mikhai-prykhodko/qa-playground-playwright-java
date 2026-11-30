package io.github.mikhaiprykhodko.qaplayground.junit;

import io.github.mikhaiprykhodko.qaplayground.data.User;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Starts the test already logged in: the session is put into the browser storage before the app
 * loads, no login through the UI. On a class it applies to all its tests; a method can override it.
 * Same as {@code test.use({ loggedInAs: 'standard' })} in the TS repo.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@Documented
public @interface LoggedInAs {
    User value();
}
