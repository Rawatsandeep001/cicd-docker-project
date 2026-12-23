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
                    set -e
                    docker pull ${DOCKER_IMAGE}:${BUILD_NUMBER}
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
