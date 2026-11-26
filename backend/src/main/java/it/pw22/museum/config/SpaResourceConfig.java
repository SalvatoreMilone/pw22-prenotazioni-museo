package it.pw22.museum.config;

import java.util.List;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;
import org.springframework.web.servlet.resource.ResourceResolverChain;

/** Serves the React build and its navigation fallback. */
@Configuration
public class SpaResourceConfig implements WebMvcConfigurer {

    /**
     * Serve the SPA entry file for the root navigation.
     *
     * @param registry the view controller registry
     */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    /**
     * Add a handler for local frontend resources.
     *
     * @param registry the resource handler registry
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(false)
                .addResolver(new SpaResourceResolver());
    }

    /** Resolves files before considering the browser navigation fallback. */
    private static class SpaResourceResolver extends PathResourceResolver {

        private static final Set<String> RESERVED_PATHS = Set.of("api", "assets", "swagger-ui", "v3", "webjars", "error");

        /**
         * Find a static resource or the entry page for an HTML navigation.
         *
         * @param request the HTTP request, if present
         * @param requestPath the path to resolve
         * @param locations the configured resource locations
         * @param chain the remaining resource resolvers
         * @return the file or null if it does not exist
         */
        @Override
        protected @Nullable Resource resolveResourceInternal(
                @Nullable HttpServletRequest request, String requestPath,
                List<? extends Resource> locations, ResourceResolverChain chain) {
            Resource resource = super.resolveResourceInternal(request, requestPath, locations, chain);
            if (resource != null || request == null || !acceptsNavigation(request, requestPath)) {
                return resource;
            }

            return super.resolveResourceInternal(request, "index.html", locations, chain);
        }

        /**
         * Check if the request can use the SPA entry page.
         *
         * @param request the HTTP request
         * @param resourcePath the path of the requested resource
         * @return true for an HTML page outside reserved paths
         */
        private boolean acceptsNavigation(HttpServletRequest request, String resourcePath) {
            String method = request.getMethod();
            if (!HttpMethod.GET.matches(method) && !HttpMethod.HEAD.matches(method)) {
                return false;
            }

            String path = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
            String root = path.split("/", 2)[0];
            if (path.contains(".") || RESERVED_PATHS.contains(root)) {
                return false;
            }

            String accept = request.getHeader(HttpHeaders.ACCEPT);
            return accept != null && accept.contains(MediaType.TEXT_HTML_VALUE);
        }
    }
}
