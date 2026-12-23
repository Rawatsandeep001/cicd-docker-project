cd ~/cicd-docker-project

cat > Jenkinsfile <<'EOF'
pipeline {
    agent any

    environment {
        DOCKER_IMAGE = "25691/cicd-docker-app"
        APP_HOST = "172.31.17.12"
    }

    stages {
        stage('Build Java Application') {
            steps {
                sh 'mvn -B clean package'
            }
        }

        stage('Build Docker Image') {
            steps {
                sh '''
                    docker build -t ${DOCKER_IMAGE}:${BUILD_NUMBER} .
                    docker tag ${DOCKER_IMAGE}:${BUILD_NUMBER} ${DOCKER_IMAGE}:latest
                '''
            }
        }

        stage('Push to Docker Hub') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'dockerhub-credentials',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh '''
                        echo "$DOCKER_PASS" | docker login -u "$DOCKER_USER" --password-stdin
                        docker push ${DOCKER_IMAGE}:${BUILD_NUMBER}
                        docker push ${DOCKER_IMAGE}:latest
                        docker logout
                    '''
                }
            }
        }

        stage('Deploy to Application EC2') {
            steps {
                withCredentials([sshUserPrivateKey(
                    credentialsId: 'app-ec2-ssh-key',
                    keyFileVariable: 'SSH_KEY',
                    usernameVariable: 'SSH_USER'
                )]) {
                    sh '''
                        ssh -i "$SSH_KEY" -o StrictHostKeyChecking=accept-new \
                            ${SSH_USER}@${APP_HOST} "
                            docker pull ${DOCKER_IMAGE}:${BUILD_NUMBER} &&
                            docker stop cicd-app-v1 || true
                            docker rm cicd-app-v1 || true
                            docker run -d --name cicd-app-v1 \
                                --restart unless-stopped \
                                -p 8081:8081 \
                                ${DOCKER_IMAGE}:${BUILD_NUMBER}
                        "
                    '''
                }
            }
        }
    }

    post {
        success {
            echo 'CI/CD pipeline completed successfully!'
        }
        failure {
            echo 'CI/CD pipeline failed. Check the stage logs.'
        }
    }
}
EOF
