# Release build rules. The app uses no reflection, and the default Android rules already keep
# the Activity and Service named in the manifest, so nothing extra is needed here.
# Keep line numbers in crash reports but hide the original file names:
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
