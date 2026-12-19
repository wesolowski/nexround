# NexRound ProGuard rules.
# Default Android optimizations apply via proguard-android-optimize.txt.
#
# Stored data (workouts, timer snapshot) is JSON via kotlinx.serialization.
# No app-specific keep rules are needed:
# - kotlinx-serialization-core ships R8 rules (META-INF/com.android.tools/r8) that keep the
#   generated serializer() and Companion of every @Serializable class.
# - The app only calls the generated serializers directly (WorkoutDto.serializer(),
#   TimerSnapshotDto.serializer()); there is no serializer<T>() lookup and no polymorphic
#   serialization, so nothing is resolved by reflection.
# - JSON keys come from the generated serializer descriptors, not from field names, so
#   obfuscated field names do not change the stored format.
# - Enum values are stored via Enum.name / valueOf, which the default rules keep.
# A new @Serializable class that is looked up by type at runtime (serializer<T>(),
# polymorphic or sealed hierarchies) needs its own keep rule here.
