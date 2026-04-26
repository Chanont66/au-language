@echo off
:: 1. ค้นหาไฟล์ .java ทั้งหมดในเครื่อง (รวมถึงในโฟลเดอร์ย่อย) มาคอมไพล์
dir /s /b *.java > sources.txt
javac -d . @sources.txt
del sources.txt

:: 2. รันโปรแกรม (ถ้าไม่มีไฟล์ example/hello.au ให้เปลี่ยนเป็น full-demo.au)
if "%1"=="" (
    java Main example/full-demo.au
) else (
    java Main %1
)

:: 3. ลบไฟล์ .class (ลบทุกที่เพื่อความสะอาด)
del /s /q *.class >nul 2>&1
