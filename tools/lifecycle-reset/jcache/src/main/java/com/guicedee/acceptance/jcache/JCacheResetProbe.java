// SPDX-License-Identifier: Apache-2.0
package com.guicedee.acceptance.jcache;

import com.google.inject.Inject;
import com.google.inject.Key;
import com.guicedee.client.IGuiceContext;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.guicedhazelcast.HazelcastClientOptions;
import com.guicedee.guicedhazelcast.HazelcastServerOptions;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import com.hazelcast.client.HazelcastClient;
import com.hazelcast.config.Config;
import com.hazelcast.core.Hazelcast;
import com.hazelcast.core.HazelcastInstance;
import org.ehcache.jsr107.EhcacheCachingProvider;
import org.ehcache.xml.XmlConfiguration;

import javax.cache.CacheManager;
import javax.cache.Caching;
import javax.cache.annotation.CacheKey;
import javax.cache.annotation.CachePut;
import javax.cache.annotation.CacheRemove;
import javax.cache.annotation.CacheResult;
import javax.cache.annotation.CacheValue;
import javax.cache.configuration.MutableConfiguration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/** Exercises the packaged JCache wrapper with owned Hazelcast and caller-owned Ehcache. */
public final class JCacheResetProbe {
    private static final String CACHE = "lifecycle-values";
    private static final String SOURCE = "JCacheResetProbe.source";

    public static void main(String[] args) throws Exception {
        String mode = args[0];
        System.setProperty("GUICEDEE_DISCOVERY_MODE", mode);
        System.setProperty("VERTX_CLUSTER_ENABLED", "false");
        System.setProperty("HAZELCAST_CLIENT_ENABLED", "false");
        System.setProperty(Caching.JAVAX_CACHE_CACHING_PROVIDER, EhcacheCachingProvider.class.getName());
        var context = IGuiceContext.instance();
        var xml = new XmlConfiguration(JCacheResetProbe.class.getResource("/jcache-reset.xml"));
        check(xml.getCacheConfigurations().containsKey("retained"), "Ehcache XML did not load through the packaged JAXB provider");
        try (var provider = Caching.getCachingProvider(); var borrowed = provider.getCacheManager()) {
            var retained = borrowed.createCache("retained", new MutableConfiguration<String, String>()
                    .setTypes(String.class, String.class));
            retained.put("shared", "retained");

            var first = startOwned(context, "a");
            check(borrowed.getCache(CACHE) == null, "The owned A interceptor used the borrowed cache");
            context.destroy();
            check(first.manager().isClosed(), "A cache manager survived destroy");
            check(!first.member().getLifecycleService().isRunning(), "A member survived destroy");
            eq("retained", retained.get("shared"));

            System.setProperty("HAZELCAST_START_LOCAL", "false");
            System.setProperty(SOURCE, "borrowed");
            var fallback = start(context);
            check(fallback.getExistingBinding(Key.get(HazelcastInstance.class)) == null,
                    "Disabled Hazelcast installed a member binding");
            verifyCache(fallback.getInstance(CachedService.class), "borrowed");
            check(borrowed.getCache(CACHE) != null, "Fallback did not use the selected Ehcache provider");
            context.destroy();
            check(!borrowed.isClosed(), "The borrowed manager closed during destroy");
            eq("retained", retained.get("shared"));

            var second = startOwned(context, "b");
            check(first.manager() != second.manager(), "B reused the A cache manager");
            check(first.member() != second.member(), "B reused the A member");
            context.destroy();
            check(second.manager().isClosed(), "B cache manager survived destroy");
            check(!second.member().getLifecycleService().isRunning(), "B member survived destroy");
            eq("retained", retained.get("shared"));

            var clientA = verifyClient(context, "client-a");
            var clientB = verifyClient(context, "client-b");
            check(clientA != clientB, "Client B reused the A cache manager");
            eq("retained", retained.get("shared"));

            System.out.println("JCACHE_RESET_OK mode=" + mode
                    + " members=A,B clients=A,B managersClosed=4 borrowed=retained disabled=Ehcache xml=loaded"
                    + " cacheResult=hit cachePut=hit cacheRemove=miss");
        } finally {
            context.destroy();
        }
    }

    private static Owned startOwned(IGuiceContext context, String marker) throws Exception {
        System.setProperty("HAZELCAST_START_LOCAL", "true");
        System.setProperty("HAZELCAST_CLUSTER_NAME", "jcache-reset-" + marker);
        System.setProperty(SOURCE, marker);
        var injector = start(context);
        var member = injector.getInstance(HazelcastInstance.class);
        eq("jcache-reset-" + marker, member.getConfig().getClusterName());
        eq(1, member.getCluster().getMembers().size());
        var manager = injector.getInstance(CacheManager.class);
        check(manager.getCache(CACHE) == null, "Cache entries carried into " + marker);
        verifyCache(injector.getInstance(CachedService.class), marker);
        check(manager.getCache(CACHE) != null, "The interceptor bypassed the injected manager");
        return new Owned(manager, member);
    }

    private static CacheManager verifyClient(IGuiceContext context, String marker) throws Exception {
        var config = new Config().setClusterName(marker);
        config.getNetworkConfig().setPort(0).getInterfaces().setEnabled(true).addInterface("127.0.0.1");
        var join = config.getNetworkConfig().getJoin();
        join.getAutoDetectionConfig().setEnabled(false);
        join.getMulticastConfig().setEnabled(false);
        config.setProperty("hazelcast.shutdownhook.enabled", "false");
        var external = Hazelcast.newHazelcastInstance(config);
        try {
            var markerMap = external.<String, String>getMap("caller-owned-jcache-marker");
            markerMap.set("shared", marker);
            var address = external.getCluster().getLocalMember().getAddress();
            System.setProperty("HAZELCAST_START_LOCAL", "false");
            System.setProperty("HAZELCAST_CLIENT_ENABLED", "true");
            System.setProperty("HAZELCAST_CLIENT_CLUSTER_NAME", marker);
            System.setProperty("HAZELCAST_CLIENT_ADDRESSES", "127.0.0.1:" + address.getPort());
            System.setProperty(SOURCE, marker);
            var injector = start(context);
            var client = injector.getInstance(HazelcastInstance.class);
            eq(marker, client.<String, String>getMap("caller-owned-jcache-marker").get("shared"));
            eq(1, HazelcastClient.getAllHazelcastClients().size());
            var manager = injector.getInstance(CacheManager.class);
            verifyCache(injector.getInstance(CachedService.class), marker);
            check(manager.getCache(CACHE) != null, "The client interceptor bypassed the injected manager");
            context.destroy();
            check(manager.isClosed(), "The client cache manager survived destroy");
            eq(0, HazelcastClient.getAllHazelcastClients().size());
            check(external.getLifecycleService().isRunning(), "The caller's Hazelcast member closed");
            eq(marker, markerMap.get("shared"));
            return manager;
        } finally {
            context.destroy();
            external.shutdown();
        }
    }

    private static com.google.inject.Injector start(IGuiceContext context) throws Exception {
        IGuiceContext.registerModule(JCacheResetProbe.class);
        var injector = context.inject();
        context.getLoadingFinished().toCompletionStage().toCompletableFuture().get(30, TimeUnit.SECONDS);
        return injector;
    }

    private static void verifyCache(CachedService service, String marker) {
        eq(marker + ":shared:1", service.get("shared"));
        eq(marker + ":shared:1", service.get("shared"));
        service.put("shared", "put-" + marker);
        eq("put-" + marker, service.get("shared"));
        service.remove("shared");
        eq(marker + ":shared:2", service.get("shared"));
    }

    private static void eq(Object expected, Object actual) {
        check(Objects.equals(expected, actual), "Expected " + expected + " but got " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private record Owned(CacheManager manager, HazelcastInstance member) {}

    @HazelcastServerOptions(joinType = HazelcastServerOptions.JoinType.NONE, autoDetection = false,
            interfacesEnabled = true, interfaces = "127.0.0.1", clustered = false)
    public static class LocalMember {}

    @HazelcastClientOptions(clusterConnectTimeoutMs = 5000)
    public static class ClusterClient {}

    public static class Index implements IGuiceDiscovery<Index> {
        @Override
        public List<Class<?>> classes() {
            return List.of(LocalMember.class, ClusterClient.class);
        }
    }

    public static class NativeConfiguration implements GuiceNativeConfiguration {
        @Override
        public void configure(GuiceNativeRegistration registration) {
            registration.reflect(LocalMember.class, ClusterClient.class, EhcacheCachingProvider.class);
            registration.intercept(CachedService.class, method -> method.isAnnotationPresent(CacheResult.class)
                    || method.isAnnotationPresent(CachePut.class) || method.isAnnotationPresent(CacheRemove.class));
        }
    }

    public static class CachedService {
        private final String marker = System.getProperty(SOURCE);
        private int calls;

        @Inject
        public CachedService() {}

        @CacheResult(cacheName = CACHE)
        public String get(@CacheKey String key) {
            return marker + ":" + key + ":" + ++calls;
        }

        @CachePut(cacheName = CACHE)
        public void put(@CacheKey String key, @CacheValue String value) {}

        @CacheRemove(cacheName = CACHE)
        public void remove(@CacheKey String key) {}
    }
}
