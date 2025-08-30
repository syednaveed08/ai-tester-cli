package com.example;

import org.junit.Test;
import org.junit.Assert;

public class TestCheck {
    // write junit test that suggests 2+2=4
    @Test
    public void testAddition() {
        int result = 2 + 2;
        Assert.assertEquals("2 + 2 should equal 4", 4, result);
    }
}