import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],

  build: {
    // Artefacto único: Vite escribe directamente dentro del classpath del módulo Maven, en la
    // ruta que Spring Boot ya sirve por defecto (classpath:/META-INF/resources/). Así no hace
    // falta ningún paso de copia y `mvn clean` limpia también la salida del frontend.
    outDir: 'target/classes/META-INF/resources',
    emptyOutDir: true,
  },

  server: {
    port: 5173,
    // En desarrollo el backend corre en otro puerto, lo que rompería la premisa de mismo origen.
    // Con este proxy el código de la aplicación usa siempre rutas relativas (/api/...) y no
    // distingue entre desarrollo y producción.
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: false,
      },
    },
  },
});
