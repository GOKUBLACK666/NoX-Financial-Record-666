#!/bin/sh

set -e

warn () {
    echo "$*"
}

die () {
    echo
    echo "$*"
    echo
    exit 1
}

APP_HOME=$(pwd -P)

APP_BASE_NAME=${0##*/}
APP_BASE_NAME=${APP_BASE_NAME#-}

MAX_FD="maximum"

warn0 () {
    echo "$*"
}

die0 () {
    echo
    echo "$*"
    echo
    exit 1
}

case "$(uname)" in
  CYGWIN* )
    cygwin=true
    ;;
  MINGW* | *Msys )
    msys=true
    ;;
  Darwin* )
    darwin=true
    ;;
  MULTICS* )
    multics=true
    ;;
  NONSTOP* )
    nonstop=true
    ;;
esac

CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar

DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'

if [ -n "$JAVA_HOME" ] ; then
    case "$JAVA_HOME" in
        *\ * )
            echo
            echo "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME"
            echo
            echo "Please set the JAVA_HOME variable in your environment to match the"
            echo "location of your Java installation."
            echo
            exit 1
        ;;
    esac
    if [ -x "$JAVA_HOME/jre/sh/java" ] ; then
        JAVACMD=$JAVA_HOME/jre/sh/java
    else
        JAVACMD=$JAVA_HOME/bin/java
    fi
    if [ ! -x "$JAVACMD" ] ; then
        echo
        echo "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME"
        echo
        echo "Please set the JAVA_HOME variable in your environment to match the"
        echo "location of your Java installation."
        echo
        exit 1
    fi
else
    JAVACMD=java
    which java >/dev/null 2>&1 || die "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.

Please set the JAVA_HOME variable in your environment to match the
location of your Java installation."
fi

if [ -n "$cygwin" ] || [ -n "$msys" ] ; then
    APP_HOME=$(cygpath --path --mixed "$APP_HOME")
    CLASSPATH=$(cygpath --path --mixed "$CLASSPATH")
fi

case "$cygwin" in
  true )
    APP_HOME=$(cygpath -w "$APP_HOME")
    ;;
esac

if [ -n "$cygwin" ] ; then
    JAVA_OPTS="$JAVA_OPTS -Dfile.encoding=UTF-8"
fi

exec "$JAVACMD" $DEFAULT_JVM_OPTS $JAVA_OPTS -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
