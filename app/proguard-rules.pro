# Readable crash traces (the mapping file is archived by CI).
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Media3 and OkHttp ship their own consumer rules.
# Add rules ONLY when a library needs them (read missing_rules.txt in the CI log first).
