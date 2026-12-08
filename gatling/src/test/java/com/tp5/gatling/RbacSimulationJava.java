package com.tp5.gatling;

import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;

import static io.gatling.javaapi.core.CoreDsl.StringBody;
import static io.gatling.javaapi.core.CoreDsl.atOnceUsers;
import static io.gatling.javaapi.core.CoreDsl.global;
import static io.gatling.javaapi.core.CoreDsl.scenario;
import static io.gatling.javaapi.http.HttpDsl.http;
import static io.gatling.javaapi.http.HttpDsl.status;

public class RbacSimulationJava extends Simulation {

    private final String baseUrl = System.getProperty("baseUrl", "http://localhost:8080");
    private final String accessToken = System.getProperty("accessToken", "");
    private final String userId = System.getProperty("userId", "2");

    private final HttpProtocolBuilder httpProtocol = http
            .baseUrl(baseUrl)
            .acceptHeader("application/json")
            .contentTypeHeader("application/json")
            .header("Authorization", "Bearer " + accessToken);

    private final ScenarioBuilder rbacScenario = scenario("RBAC Add Location")
            .exec(session -> {
                if (accessToken.isBlank()) {
                    throw new IllegalStateException("Missing -DaccessToken=<jwt>");
                }
                return session;
            })
            .exec(
                    http("add-location")
                            .post("/location/add")
                            .body(StringBody("{\"userId\": " + userId + ", \"latitude\": 47.2184, \"longitude\": -1.5536, \"altitude\": 10.2}"))
                            .check(status().in(200, 201))
            );

    {
        setUp(rbacScenario.injectOpen(atOnceUsers(100)))
                .protocols(httpProtocol)
                .assertions(
                        global().responseTime().mean().lt(2000),
                        global().failedRequests().percent().lt(5.0)
                );
    }
}
