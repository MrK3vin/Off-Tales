package com.offtales.app;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.assertNotNull;

@RunWith(RobolectricTestRunner.class)
public class RobolectricSmokeTest {
    @Test
    public void androidApplicationIsAvailable() {
        assertNotNull(RuntimeEnvironment.getApplication());
    }
}
