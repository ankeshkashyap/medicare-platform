import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// The API gateway allows the origins http://localhost:5173 and http://localhost:3000
export default defineConfig({
  plugins: [react()],
  server: { port: 5173 },
});
