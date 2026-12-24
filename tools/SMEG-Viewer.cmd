@echo off
rem Uses the project's existing Ubuntu WSL checkout.
wsl.exe -d Ubuntu -- bash -lc "cd ~/C4-Cactus-SMEG-Rally && bash tools/resource-viewer.sh"
if errorlevel 1 pause
