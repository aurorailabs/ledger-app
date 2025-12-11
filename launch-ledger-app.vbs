Set WshShell = CreateObject("WScript.Shell")
Set fso = CreateObject("Scripting.FileSystemObject")

' Get the directory where this script is located
ScriptDir = fso.GetParentFolderName(WScript.ScriptFullName)
WshShell.CurrentDirectory = ScriptDir

' JAR file name
JarFile = "ledger-app-0.0.1-SNAPSHOT.jar"
JarPath = ScriptDir & "\" & JarFile

' Check if JAR file exists
If Not fso.FileExists(JarPath) Then
    MsgBox "ERROR: JAR file not found: " & JarFile & vbCrLf & vbCrLf & "Please ensure the JAR file is in the same directory as this script.", vbCritical, "Ledger App Launcher"
    WScript.Quit
End If

' Find Java
JavaExe = ""
JavaFound = False

' Method 1: Check if java is in PATH
On Error Resume Next
Set oExec = WshShell.Exec("java -version")
If Err.Number = 0 Then
    oExec.StdOut.Close
    oExec.StdErr.Close
    JavaExe = "java"
    JavaFound = True
End If
Err.Clear
On Error Goto 0

' Method 2: Try JAVA_HOME
If Not JavaFound Then
    JavaHome = WshShell.Environment("PROCESS")("JAVA_HOME")
    If JavaHome <> "" Then
        TestPath = JavaHome & "\bin\java.exe"
        If fso.FileExists(TestPath) Then
            JavaExe = TestPath
            JavaFound = True
        End If
    End If
End If

' Method 3: Search dynamically in C:\Program Files\Java (any version)
If Not JavaFound Then
    JavaBasePath = "C:\Program Files\Java"
    If fso.FolderExists(JavaBasePath) Then
        Set JavaFolder = fso.GetFolder(JavaBasePath)
        For Each SubFolder In JavaFolder.SubFolders
            TestPath = SubFolder.Path & "\bin\java.exe"
            If fso.FileExists(TestPath) Then
                ' Verify it works
                On Error Resume Next
                Set oExec = WshShell.Exec("""" & TestPath & """ -version")
                If Err.Number = 0 Then
                    oExec.StdOut.Close
                    oExec.StdErr.Close
                    JavaExe = TestPath
                    JavaFound = True
                    Exit For
                End If
                Err.Clear
                On Error Goto 0
            End If
        Next
    End If
End If

' Method 4: Try common specific paths as fallback
If Not JavaFound Then
    CommonPaths = Array( _
        "C:\Program Files\Java\jre-17\bin\java.exe", _
        "C:\Program Files\Java\jdk-17\bin\java.exe", _
        "C:\Program Files (x86)\Java\jre-17\bin\java.exe", _
        "C:\Program Files\Java\jre-21\bin\java.exe", _
        "C:\Program Files\Java\jdk-21\bin\java.exe", _
        "C:\Program Files\Java\jre-11\bin\java.exe", _
        "C:\Program Files\Java\jdk-11\bin\java.exe" _
    )
    
    For Each Path In CommonPaths
        If fso.FileExists(Path) Then
            JavaExe = Path
            JavaFound = True
            Exit For
        End If
    Next
End If

' If Java not found, show error
If Not JavaFound Then
    MsgBox "ERROR: Java not found!" & vbCrLf & vbCrLf & "Please install Java 17 or later." & vbCrLf & "Download from: https://adoptium.net/", vbCritical, "Ledger App Launcher"
    WScript.Quit
End If

' Launch the Launcher using Spring Boot loader (hidden window - no command prompt)
On Error Resume Next

' Method 1: Use -jar with loader.main property (correct for Spring Boot executable JARs)
Command = """" & JavaExe & """ -Dloader.main=com.ledger.Launcher -jar """ & JarPath & """"
WshShell.Run Command, 0, False

' Method 2: Fallback - try PropertiesLauncher directly
If Err.Number <> 0 Then
    Err.Clear
    Command = """" & JavaExe & """ -cp """ & JarPath & """ org.springframework.boot.loader.PropertiesLauncher --loader.main=com.ledger.Launcher"
    WshShell.Run Command, 0, False
End If

' If still fails, show error
If Err.Number <> 0 Then
    MsgBox "ERROR: Failed to launch the application." & vbCrLf & vbCrLf & "Error: " & Err.Description & vbCrLf & vbCrLf & "Please ensure:" & vbCrLf & "1. JAR file is not corrupted" & vbCrLf & "2. Java 17+ is installed" & vbCrLf & "3. Run launch-ledger-app.bat for detailed error messages", vbCritical, "Ledger App Launcher"
End If

On Error Goto 0

Set WshShell = Nothing
Set fso = Nothing
