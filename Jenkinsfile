// Release artifacts are built with the minimum supported JDK (17), then the tests run on newer LTS JDKs.
// Stages run sequentially because they share the workspace (and target/ directory).
def mavenArgs = '-u root -v mavenVolume:/root/.m2 -v gpgKeyVolume:/root/.gnupg'

pipeline {
    agent any
    stages {
        stage('build (JDK 17)') {
            agent { docker { image 'maven:3.9-eclipse-temurin-17'; args mavenArgs; reuseNode true } }
            steps {
                sh 'mvn -B clean package'
            }
        }
        stage('test (JDK 21)') {
            agent { docker { image 'maven:3.9-eclipse-temurin-21'; args mavenArgs; reuseNode true } }
            steps {
                sh 'mvn -B clean test'
            }
        }
        stage('test (JDK 25)') {
            agent { docker { image 'maven:3.9-eclipse-temurin-25'; args mavenArgs; reuseNode true } }
            steps {
                sh 'mvn -B clean test'
            }
        }
        stage('install (JDK 17)') {
            agent { docker { image 'maven:3.9-eclipse-temurin-17'; args mavenArgs; reuseNode true } }
            steps {
                sh 'mvn -B clean install -DskipTests'
            }
        }
//        stage('sign') {
//            steps {
//                sh 'export GPG_TTY=`ps -p 1 | tail -n 1 | awk \'{ print "/dev/" $2 }\'`; printenv; mvn -X package gpg:sign -Possrh -DskipTests'
//                sh 'export GPG_TTY=/dev/pts/0; sleep 20s; mvn package gpg:sign -Possrh -DskipTests'
//            }
//        }
    }
}