package com.i2i.assignment;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * In this class I define the REST endpoints of the app. I keep it in the same
 * package as the main class so Spring's component scan finds it on its own —
 * I don't have to register it anywhere.
 */
// @RestController tells Spring this class answers HTTP requests, and that
// whatever my methods return goes straight into the response body as text
// (without it, Spring would look for an HTML template instead).
@RestController
public class HelloController {

    // @GetMapping("/") connects HTTP GET requests for the root URL
    // (http://localhost:8080/) to this method. The returned String is the
    // whole response, sent back with status 200 OK.
    @GetMapping("/")
    public String home() {
        return "Welcome to i2i Academy";
    }

    // Same idea for /hello — I added a second endpoint so I can show that
    // one controller can serve as many paths as I want.
    @GetMapping("/hello")
    public String hello() {
        return "Welcome to i2i Academy";
    }
}
