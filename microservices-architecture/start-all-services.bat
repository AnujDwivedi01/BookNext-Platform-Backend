@echo off
echo ============================================
echo   BookNext - Starting All Microservices
echo ============================================
echo.

:: Start Eureka Server FIRST (service registry - others depend on it)
echo [1/10] Starting Eureka Server...
start "Eureka Server" cmd /c "cd eureka-server && mvnw.cmd spring-boot:run || mvn spring-boot:run"
ping -n 21 127.0.0.1 >nul

:: Start Auth Service
echo [2/10] Starting Auth Service...
start "Auth Service" cmd /c "cd auth_service && mvnw.cmd spring-boot:run || mvn spring-boot:run"
ping -n 6 127.0.0.1 >nul

:: Start Book Service
echo [3/10] Starting Book Service...
start "Book Service" cmd /c "cd book-service && mvnw.cmd spring-boot:run || mvn spring-boot:run"
ping -n 6 127.0.0.1 >nul

:: Start Cart Service
echo [4/10] Starting Cart Service...
start "Cart Service" cmd /c "cd cart-service && mvnw.cmd spring-boot:run || mvn spring-boot:run"
ping -n 6 127.0.0.1 >nul

:: Start Order Service
echo [5/10] Starting Order Service...
start "Order Service" cmd /c "cd order-service && mvnw.cmd spring-boot:run || mvn spring-boot:run"
ping -n 6 127.0.0.1 >nul

:: Start Notification Service
echo [6/10] Starting Notification Service...
start "Notification Service" cmd /c "cd notification-service && mvnw.cmd spring-boot:run || mvn spring-boot:run"
ping -n 6 127.0.0.1 >nul

:: Start Review Service
echo [7/10] Starting Review Service...
start "Review Service" cmd /c "cd review-service && mvnw.cmd spring-boot:run || mvn spring-boot:run"
ping -n 6 127.0.0.1 >nul

:: Start Wallet Service
echo [8/10] Starting Wallet Service...
start "Wallet Service" cmd /c "cd wallet-service && mvnw.cmd spring-boot:run || mvn spring-boot:run"
ping -n 6 127.0.0.1 >nul

:: Start Wishlist Service
echo [9/10] Starting Wishlist Service...
start "Wishlist Service" cmd /c "cd wishlist-service && mvnw.cmd spring-boot:run || mvn spring-boot:run"
ping -n 6 127.0.0.1 >nul

:: Start API Gateway (as requested, after other services)
echo [10/10] Starting API Gateway...
start "API Gateway" cmd /c "cd api-gateway && mvnw.cmd spring-boot:run || mvn spring-boot:run"
timeout /t 5 /nobreak >nul

echo.
echo ============================================
echo   All services launched!
echo   Each service runs in its own window.
echo   Close individual windows to stop services.
echo ============================================
echo.
pause
