def call(Map config = [:]) {
    def images = config.images ?: []
    
    if (images.isEmpty()) {
        error "Docker Build Error: 'images' list is empty. Please provide a list of images to build."
    }

    images.each { img ->
        def name = img.name
        def path = img.path
        def tag = img.tag ?: 'latest'

        if (!name || !path) {
            error "Docker Build Error: Image 'name' and 'path' are required."
        }

        echo "Building Docker Image: ${name}:${tag} from path ${path}..."
        
        sh """
            set -e
            docker build -t ${name}:${tag} ${path}
            echo "Successfully built ${name}:${tag}"
        """
    }
    
    echo "All Docker images built successfully."
}
