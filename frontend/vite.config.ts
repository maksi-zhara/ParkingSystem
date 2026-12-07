import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";

const devPort = Number(process.env.FRONTEND_DEV_PORT) || 5175;
const backendPort = process.env.BACKEND_PORT || "8082";

export default defineConfig({
  plugins: [react()],
  server: {
    port: devPort,
    strictPort: true,
    proxy: {
      "/api": {
        target: `http://127.0.0.1:${backendPort}`,
        changeOrigin: true
      }
    }
  },
  test: {
    environment: "jsdom",
    setupFiles: "./src/test/setup.ts"
  }
});
