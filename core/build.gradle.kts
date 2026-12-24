plugins { kotlin("jvm") }
kotlin { jvmToolchain(17) }
dependencies { implementation("com.google.code.gson:gson:2.14.0"); testImplementation("junit:junit:4.13.2") }
