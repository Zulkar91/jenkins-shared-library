def call(Map config = [:]) {

    def credentialsId = config.credentialsId ?: 'docker-cred'
    def keepCount     = config.keepCount ?: 3
    def images        = config.images ?: []   

    if (images.isEmpty()) {
        error "Docker Cleanup Error: 'images' list is empty. Please provide image names to cleanup."
    }

    withCredentials([
        usernamePassword(
            credentialsId: credentialsId,
            usernameVariable: 'DOCKER_USER',
            passwordVariable: 'DOCKER_PASS'
        )
    ]) {
        sh """
            set -eu

            echo "Cleaning up old local Docker images..."
            echo "Keeping the latest ${keepCount} numbered builds for: ${images.join(', ')}"

            for IMAGE_NAME in ${images.join(' ')}; do
                echo "Cleaning up: \${DOCKER_USER}/\${IMAGE_NAME}"

                # Remove old numbered tags of the Docker Hub image names
                docker images --format "{{.Repository}}:{{.Tag}}" \
                    | grep -F "\${DOCKER_USER}/\${IMAGE_NAME}:" \
                    | grep -E ':[0-9]+\$' \
                    | sort -t: -k2,2nr \
                    | tail -n +\$(( ${keepCount} + 1 )) \
                    | xargs -r docker rmi -f || true

                # Remove all numbered local build tags (without the username prefix)
                docker images --format "{{.Repository}}:{{.Tag}}" \
                    | grep -E "^\${IMAGE_NAME}:[0-9]+\$" \
                    | xargs -r docker rmi -f || true
            done

            # Remove dangling images
            docker image prune -f

            echo "Docker cleanup completed."
        """
    }
}
