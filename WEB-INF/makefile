TOMCAT=/opt/tomcat
WEBAPP=$(TOMCAT)/webapps/xcis-api
LIB=$(WEBAPP)/WEB-INF/lib

SRC_DIR=src
BUILD_DIR=classes

CLASSPATH := $(WEBAPP)/WEB-INF/classes
CLASSPATH := $(CLASSPATH):$(TOMCAT)/lib/jakarta.servlet-api-6.1.0.jar
CLASSPATH := $(CLASSPATH):$(LIB)/apache-xml-xerces.jar
CLASSPATH := $(CLASSPATH):$(LIB)/commons-io-2.6.jar
CLASSPATH := $(CLASSPATH):$(LIB)/json-20190722.jar
CLASSPATH := $(CLASSPATH):$(LIB)/log4j-1.2.17.jar
CLASSPATH := $(CLASSPATH):$(LIB)/mysql-connector-java-8.0.11.jar
CLASSPATH := $(CLASSPATH):$(LIB)/bcprov-jdk18on-1.78.1.jar
CLASSPATH := $(CLASSPATH):$(LIB)/jakarta.mail-api-2.1.3.jar
CLASSPATH := $(CLASSPATH):$(LIB)/angus-mail-2.0.3.jar
CLASSPATH := $(CLASSPATH):$(LIB)/msal4j-1.17.2.jar
CLASSPATH := $(CLASSPATH):$(LIB)/accessors-smart-2.5.0.jar
CLASSPATH := $(CLASSPATH):$(LIB)/angus-activation-2.0.2.jar
CLASSPATH := $(CLASSPATH):$(LIB)/asm-9.3.jar
CLASSPATH := $(CLASSPATH):$(LIB)/content-type-2.2.jar
CLASSPATH := $(CLASSPATH):$(LIB)/gson-2.10.1.jar
CLASSPATH := $(CLASSPATH):$(LIB)/jakarta.activation-api-2.1.3.jar
CLASSPATH := $(CLASSPATH):$(LIB)/json-smart-2.5.0.jar
CLASSPATH := $(CLASSPATH):$(LIB)/nimbus-jose-jwt-9.37.3.jar
CLASSPATH := $(CLASSPATH):$(LIB)/oauth2-oidc-sdk-11.9.1.jar
CLASSPATH := $(CLASSPATH):$(LIB)/slf4j-api-2.0.9.jar

# ---- Pi 5 hardware info library (provides Pi5HardwareServlet at /xcispi5hwrest) ----
# Source checkout of pi5-hwinfo; override with `make pi5hw-jar PI5HW_SRC=/path/to/pi5-hwinfo`.
PI5HW_SRC ?= $(TOMCAT)/lib/pi5-hwinfo
PI5HW_JAR = pi5-hwinfo-1.0.0.jar
CLASSPATH := $(CLASSPATH):$(LIB)/$(PI5HW_JAR)

# ---- Anthropic Java SDK 3.14.0 and its dependencies (from Maven Central) ----
# Jackson moved from 2.17.1 to 2.19.4 for the SDK; `make anthropic-jars` removes the old jars.
MAVEN=https://repo1.maven.org/maven2
ANTHROPIC_JARS = \
  com/anthropic/anthropic-java/3.14.0/anthropic-java-3.14.0.jar \
  com/anthropic/anthropic-java-client-okhttp/3.14.0/anthropic-java-client-okhttp-3.14.0.jar \
  com/anthropic/anthropic-java-core/3.14.0/anthropic-java-core-3.14.0.jar \
  com/squareup/okhttp3/okhttp/4.12.0/okhttp-4.12.0.jar \
  com/squareup/okio/okio-jvm/3.6.0/okio-jvm-3.6.0.jar \
  org/jetbrains/kotlin/kotlin-stdlib/1.9.25/kotlin-stdlib-1.9.25.jar \
  org/jetbrains/kotlin/kotlin-reflect/1.9.25/kotlin-reflect-1.9.25.jar \
  org/jetbrains/kotlin/kotlin-stdlib-jdk8/1.9.10/kotlin-stdlib-jdk8-1.9.10.jar \
  org/jetbrains/kotlin/kotlin-stdlib-jdk7/1.9.10/kotlin-stdlib-jdk7-1.9.10.jar \
  org/jetbrains/annotations/13.0/annotations-13.0.jar \
  com/fasterxml/jackson/core/jackson-core/2.19.4/jackson-core-2.19.4.jar \
  com/fasterxml/jackson/core/jackson-databind/2.19.4/jackson-databind-2.19.4.jar \
  com/fasterxml/jackson/core/jackson-annotations/2.19.4/jackson-annotations-2.19.4.jar \
  com/fasterxml/jackson/datatype/jackson-datatype-jdk8/2.19.4/jackson-datatype-jdk8-2.19.4.jar \
  com/fasterxml/jackson/datatype/jackson-datatype-jsr310/2.19.4/jackson-datatype-jsr310-2.19.4.jar \
  com/fasterxml/jackson/module/jackson-module-kotlin/2.19.4/jackson-module-kotlin-2.19.4.jar \
  com/github/victools/jsonschema-generator/4.38.0/jsonschema-generator-4.38.0.jar \
  com/github/victools/jsonschema-module-jackson/4.38.0/jsonschema-module-jackson-4.38.0.jar \
  com/github/victools/jsonschema-module-swagger-2/4.38.0/jsonschema-module-swagger-2-4.38.0.jar \
  com/fasterxml/classmate/1.7.0/classmate-1.7.0.jar \
  io/swagger/core/v3/swagger-annotations/2.2.50/swagger-annotations-2.2.50.jar \
  com/google/errorprone/error_prone_annotations/2.50.0/error_prone_annotations-2.50.0.jar \
  io/opentelemetry/opentelemetry-api/1.62.0/opentelemetry-api-1.62.0.jar \
  io/opentelemetry/opentelemetry-context/1.62.0/opentelemetry-context-1.62.0.jar \
  io/opentelemetry/opentelemetry-common/1.62.0/opentelemetry-common-1.62.0.jar \
  com/standardwebhooks/standardwebhooks/1.2.0/standardwebhooks-1.2.0.jar

# Join with ':' and no spaces (javac treats "foo.jar :" as a different path).
empty :=
space := $(empty) $(empty)
CLASSPATH := $(CLASSPATH):$(subst $(space),:,$(strip $(addprefix $(LIB)/,$(notdir $(ANTHROPIC_JARS)))))
OLD_JACKSON_JARS = jackson-core-2.17.1.jar jackson-databind-2.17.1.jar jackson-annotations-2.17.1.jar

SOURCES=$(shell find $(SRC_DIR) -name "*.java")

all: $(BUILD_DIR) compile

$(BUILD_DIR):
	mkdir -p $(BUILD_DIR)

# No sudo: the classes folder belongs to tomcat, who runs the build.
compile:
	javac -classpath "$(CLASSPATH)" -d $(BUILD_DIR) $(SOURCES)

clean:
	sudo rm -rf $(BUILD_DIR)

# Download the Anthropic SDK jars into WEB-INF/lib (skips ones already there)
# and remove the old Jackson 2.17.1 jars. Run once, then `make` and `make restart`.
anthropic-jars:
	for p in $(ANTHROPIC_JARS); do \
	  f=$$(basename $$p); \
	  [ -f $(LIB)/$$f ] || { sudo curl -fsSL -o $(LIB)/$$f.part $(MAVEN)/$$p \
	    && sudo mv $(LIB)/$$f.part $(LIB)/$$f; } || exit 1; \
	done
	cd $(LIB) && sudo rm -f $(OLD_JACKSON_JARS)

# Build the pi5-hwinfo jar (servlet included) and install it into WEB-INF/lib. Then `make restart`.
pi5hw-jar:
	sudo SERVLET_API=$(TOMCAT)/lib/jakarta.servlet-api-6.1.0.jar sh $(PI5HW_SRC)/build.sh
	sudo cp $(PI5HW_SRC)/build/pi5-hwinfo.jar $(LIB)/$(PI5HW_JAR)

.PHONY: all compile clean restart anthropic-jars pi5hw-jar

# Restart through systemd, so Tomcat runs as the tomcat user. Calling
# shutdown.sh/startup.sh with sudo started it as root and left tomcat.service failed.
restart:
	sudo systemctl restart tomcat
