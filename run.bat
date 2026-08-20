@echo off
REM Arranca FlowBoard en modo desarrollo: la API en el puerto 8080 y Vite en el 5173.
REM Vite proxea /api al backend, de modo que el frontend usa rutas relativas igual que en produccion.
REM
REM Para probar el artefacto unico (backend sirviendo la SPA compilada):
REM   mvnw.cmd clean package  ^&^&  java -jar api\target\flow-board-0.0.1-SNAPSHOT.jar

cd /d "%~dp0"

if not exist "development.env" (
  echo Falta el fichero development.env en la raiz del repositorio.
  echo Copialo de development.env.example y rellena JWT_SECRET_KEY y MAIL_PASSWORD.
  exit /b 1
)

echo ==^> Arrancando la API en http://localhost:8080
start "FlowBoard API" cmd /c "mvnw.cmd -pl api -am spring-boot:run -Dfrontend.skip=true"

echo ==^> Esperando a que la API arranque...
timeout /t 20 /nobreak >nul

if not exist "frontend\node_modules" (
  echo ==^> Instalando dependencias del frontend...
  pushd frontend
  call npm ci --no-audit --no-fund
  popd
)

echo ==^> Arrancando el frontend en http://localhost:5173
pushd frontend
call npm run dev
popd

echo Cierra manualmente la ventana "FlowBoard API" para detener el backend.
pause
