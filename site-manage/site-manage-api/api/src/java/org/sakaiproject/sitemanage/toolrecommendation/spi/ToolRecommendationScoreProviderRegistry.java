package org.sakaiproject.sitemanage.toolrecommendation.spi;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/**
 * Providers that implement {@link ToolRecommendationScoreProvider} register themselves with this
 * registry on startup. This allows a list of services to be installed by default but then have only
 * the configured ones called upon to be run.
 *
 * <p>The ID provided for the registration must be unique and is the one to be used in
 * sakai.properties
 */
@Slf4j
public class ToolRecommendationScoreProviderRegistry {

  private static ToolRecommendationScoreProviderRegistry instance;

  // holds a map of id to provider class
  // must be thread safe
  @Getter
  private final Map<String, ToolRecommendationScoreProvider> registry = new ConcurrentHashMap<>();

  private ToolRecommendationScoreProviderRegistry() {
    // no instances
  }

  /**
   * Get an instance of the {@link ToolRecommendationScoreProviderRegistry} so that services can
   * register/unregister themselves
   *
   * @return the instance as a singleton
   */
  public static synchronized ToolRecommendationScoreProviderRegistry getInstance() {
    if (instance == null) {
      instance = new ToolRecommendationScoreProviderRegistry();
    }
    return instance;
  }

  /**
   * Register a {@link ToolRecommendationScoreProvider} service
   *
   * @param id the id to register the provider with
   * @param provider the service to register
   */
  public synchronized void register(
      final String id, final ToolRecommendationScoreProvider provider) {

    this.registry.put(id, provider);
    log.info("Added registration for {} as {}", id, provider);
  }

  /**
   * Unregister a {@link ToolRecommendationScoreProvider} service
   *
   * @param id the provider id to be unregistered
   */
  public synchronized void unregister(final String id) {

    if (isRegistered(id)) {
      log.info("Unregistering ToolRecommendationScoreProvider for {}", id);
      this.registry.remove(id);
    }
  }

  /**
   * Checks if a service is registered already for this id
   *
   * @param id the provider id to check the registry for
   * @return
   */
  private boolean isRegistered(final String id) {
    return this.registry.containsKey(id);
  }
}
