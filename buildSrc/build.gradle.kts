plugins {
	`java-gradle-plugin`
}

repositories {
	maven("https://maven.kikugie.dev/releases")
	mavenCentral()
}

dependencies {
	compileOnly("dev.kikugie:stonecutter:0.10.1")
}

gradlePlugin {
	plugins {
		register("mod") {
			id = "structure-modernizer.mod"
			implementationClass = "com.ewanhowell.structuremodernizer.gradle.ModPlugin"
		}
	}
}
