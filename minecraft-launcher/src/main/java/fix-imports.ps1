$files = Get-ChildItem "C:\Users\Wincent\Desktop\Programmieren\KitlerClient\minecraft-launcher\src\main\java" -Recurse -Filter "*.java"
foreach ($file in $files) {
    $content = Get-Content $file.FullName -Raw
    $content = $content -replace 'import de\.NeoKit\.launcher\.utils\.Logger;', 'import de.neokit.launcher.utils.NeoKitLogger;'
    $content = $content -replace 'Logger\.', 'NeoKitLogger.'
    Set-Content $file.FullName -Value $content
}