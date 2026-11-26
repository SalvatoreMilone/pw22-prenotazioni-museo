import { fileURLToPath, URL } from "node:url";
import tailwindcss from "@tailwindcss/vite";
import react from "@vitejs/plugin-react";
import { defineConfig, loadEnv } from "vite";

/**
 * Set the build options and the local development proxy.
 *
 * @param config - The Vite context that selects the environment files.
 * @returns The Vite configuration for this mode.
 */
export default defineConfig(function configureVite(config) {
  const environment = loadEnv(config.mode, process.cwd(), "VITE_");

  return {
    plugins: [react(), tailwindcss()],
    resolve: {
      alias: {
        "@": fileURLToPath(new URL("./src", import.meta.url)),
      },
    },
    server: {
      host: "127.0.0.1",
      port: 5173,
      strictPort: true,
      proxy: {
        "/api": {
          target: environment.VITE_API_TARGET || "http://127.0.0.1:8080",
        },
      },
    },
  };
});
