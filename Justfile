help:
	just --list

clean:
    rm -rf build

build:
	javac -d build --module-source-path src --module ekobadd.deadnaught
	javac --module-path build --add-modules ekobadd.geometry Main.java

rebuild: clean build

run:
	java -Xmx16384m --module-path build --add-modules ekobadd.deadnaught Main

document:
	javadoc --release 21 -private -d docs --module-source-path src --module ekobadd.geometry,ekobadd.test -Xdoclint:all,-missing