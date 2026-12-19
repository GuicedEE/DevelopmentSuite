// SPDX-License-Identifier: Apache-2.0
package probe;

import com.guicedee.client.IGuiceContext;
import jakarta.enterprise.inject.spi.CDI;
import jakarta.ws.rs.core.Response;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

public final class CoreProfile10 {
    public static void main(String[] args) throws Exception {
        verifyApi("jakarta.annotation", "2.1.1", "jakarta.annotation.ManagedBean");
        verifyApi("jakarta.cdi", "4.0.1", "jakarta.enterprise.inject.spi.BeanContainer");
        verifyApi("jakarta.cdi.lang.model", "4.0.1", "jakarta.enterprise.lang.model.declarations.ClassInfo");
        verifyApi("jakarta.interceptor", "2.1.0", "jakarta.interceptor.InvocationContext");
        verifyApi("jakarta.inject", "2.0.1", "jakarta.inject.Inject");
        verifyApi("jakarta.ws.rs", "3.1.0", "jakarta.ws.rs.core.Response");
        verifyApi("jakarta.json", "2.1.3", "jakarta.json.Json");
        verifyApi("jakarta.json.bind", "3.0.4", "jakarta.json.bind.Jsonb");
        verifyApi("jakarta.el", "5.0.1", "jakarta.el.ELResolver");

        var context = IGuiceContext.instance();
        try {
            context.inject();
            context.getLoadingFinished().toCompletionStage().toCompletableFuture().get(35, TimeUnit.SECONDS);
            var manager = CDI.current().getBeanManager();
            require("com.guicedee.cdi".equals(manager.getClass().getModule().getName()),
                    "CDI provider did not come from Guiced");
            try (var response = Response.ok("core-profile-10").build()) {
                require(response.getStatus() == 200 && "core-profile-10".equals(response.getEntity()),
                        "Guiced REST delegate did not build the expected response");
                require("com.guicedee.rest".equals(response.getClass().getModule().getName()),
                        "REST response did not come from Guiced");
            }
            try (var client = HttpClient.newHttpClient()) {
                var uri = URI.create("http://127.0.0.1:" + System.getProperty("HTTP_PORT") + "/health");
                var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5)).build();
                var reply = client.send(request, HttpResponse.BodyHandlers.ofString());
                require(reply.statusCode() == 200 && reply.body().contains("\"UP\""),
                        "Guiced Health endpoint failed: " + reply.statusCode() + " " + reply.body());
            }
            System.out.println("Guiced CDI, REST delegate and HTTP Health passed.");
        } finally {
            context.destroy();
        }
    }

    private static void verifyApi(String name, String version, String marker) {
        var boot = ModuleLayer.boot();
        var module = boot.findModule(name).orElseThrow();
        require(version.equals(module.getDescriptor().rawVersion().orElseThrow()),
                "Unexpected version for " + module);
        require(Class.forName(module, marker) != null, marker + " is missing from " + module);
        for (String pkg : module.getPackages()) {
            var owners = boot.modules().stream().filter(owner -> owner.getPackages().contains(pkg)).toList();
            require(owners.equals(java.util.List.of(module)), pkg + " has unexpected owners " + owners);
        }
        var location = boot.configuration().findModule(name).orElseThrow().reference().location().orElseThrow();
        System.out.printf("%s@%s owns %d packages in %s%n", name, version, module.getPackages().size(), location);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
