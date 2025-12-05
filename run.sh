#!/bin/bash

echo "=== Compiling Files ==="
javac FileShareServerUI.java
javac AnalyticsDashboard.java
javac FileShareClientUI.java

if [ $? -eq 0 ]; then
    echo "✓ Compilation successful!"
    echo ""
    echo "=== Starting Server ==="
    java FileShareServerUI &
    
    sleep 2
    
    echo "=== Starting Client ==="
    java FileShareClientUI &
    
    echo ""
    echo "✓ Server and Client started!"
    echo "  - Login: admin / admin123"
    echo "  - Click 'Analytics Dashboard' on server"
else
    echo "✗ Compilation failed!"
fi