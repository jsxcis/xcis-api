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
CLASSPATH := $(CLASSPATH):$(LIB)/jackson-core-2.17.1.jar
CLASSPATH := $(CLASSPATH):$(LIB)/jackson-databind-2.17.1.jar
CLASSPATH := $(CLASSPATH):$(LIB)/jackson-annotations-2.17.1.jar

SOURCES=$(shell find $(SRC_DIR) -name "*.java")

all: $(BUILD_DIR) compile

$(BUILD_DIR):
	sudo mkdir -p $(BUILD_DIR)

compile:
	sudo javac -classpath "$(CLASSPATH)" -d $(BUILD_DIR) $(SOURCES)

clean:
	sudo rm -rf $(BUILD_DIR)

restart:
	sudo $(TOMCAT)/bin/shutdown.sh
	sudo $(TOMCAT)/bin/startup.sh
