
pipeline {
    agent any

    parameters {
        string(
            name: 'DEPLOY_VERSION',
            defaultValue: '',
            description: 'Enter an existing Docker image version for rollback. Leave blank for a new deployment.'
        )
    }

    environment {
        DOCKER_IMAGE = "25691/cicd-docker-app"
        APP_HOST = "172.31.15.134"
    }

    stages {

        stage('Build Java Application') {
            when {
                expression { !params.DEPLOY_VERSION?.trim() }
            }
            steps {
                sh 'mvn -B clean package'
            }
        }

        stage('Build Docker Image') {
            when {
                expression { !params.DEPLOY_VERSION?.trim() }
            }
            steps {
                sh 'docker build -t ${DOCKER_IMAGE}:${BUILD_NUMBER} .'
            }
        }

        stage('Push to Docker Hub') {
            when {
                expression { !params.DEPLOY_VERSION?.trim() }
            }
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'dockerhub-credentials',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh '''
                        set -e

                        echo "$DOCKER_PASS" | docker login \
                            -u "$DOCKER_USER" --password-stdin

                        docker push ${DOCKER_IMAGE}:${BUILD_NUMBER}

                        docker logout
                    '''
                }
            }
        }

        stage('Deploy to Application EC2') {
            steps {
                script {
                    def deployTag = params.DEPLOY_VERSION?.trim()

                    if (!deployTag) {
                        deployTag = env.BUILD_NUMBER
                    }

                    if (!(deployTag ==~ /[0-9]+/)) {
                        error("Invalid deployment version: ${deployTag}")
                    }

                    env.SELECTED_IMAGE = "${env.DOCKER_IMAGE}:${deployTag}"

                    echo "Selected Docker image: ${env.SELECTED_IMAGE}"
                }

                withCredentials([sshUserPrivateKey(
                    credentialsId: 'app-ec2-ssh-key',
                    keyFileVariable: 'SSH_KEY',
                    usernameVariable: 'SSH_USER'
                )]) {
                    sh '''
                        set -e

                        ssh -i "$SSH_KEY" \
                            -o StrictHostKeyChecking=accept-new \
                            "${SSH_USER}@${APP_HOST}" \
                            "bash -s -- '${SELECTED_IMAGE}'" <<'REMOTE'

set -e

NEW_IMAGE="$1"

echo "Recording previous image..."

OLD_IMAGE=$(docker inspect \
    --format='{{.Config.Image}}' \
    cicd-app-v1 2>/dev/null || true)

echo "Pulling new image: $NEW_IMAGE"

docker pull "$NEW_IMAGE"

echo "Removing old container..."

docker rm -f cicd-app-v1 >/dev/null 2>&1 || true

echo "Starting new container..."

docker run -d \
    --name cicd-app-v1 \
    --restart unless-stopped \
    -p 8081:8081 \
    "$NEW_IMAGE"

echo "Checking application health..."

HEALTHY=false

for i in $(seq 1 12); do
    if curl -fsS http://localhost:8081/ >/dev/null; then
        HEALTHY=true
        break
    fi
    sleep 5
done

if [ "$HEALTHY" = true ]; then
    echo "New deployment successful!"
else
    echo "Deployment failed. Starting rollback..."

    docker rm -f cicd-app-v1 >/dev/null 2>&1 || true

    if [ -n "$OLD_IMAGE" ]; then
        docker run -d \
            --name cicd-app-v1 \
            --restart unless-stopped \
            -p 8081:8081 \
            "$OLD_IMAGE"

        echo "Previous image restored: $OLD_IMAGE"
        echo "Verifying restored application..."

        for i in $(seq 1 12); do
            if curl -fsS http://localhost:8081/ >/dev/null; then
                echo "Rollback successful! Previous application is healthy."
                exit 1
            fi
            sleep 5
        done

        echo "CRITICAL: Rollback application is also unhealthy."
    else
        echo "No previous image available for rollback."
    fi

    exit 1
fi

REMOTE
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

