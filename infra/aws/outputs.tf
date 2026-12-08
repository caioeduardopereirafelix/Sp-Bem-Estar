output "url" {
  value = "https://${local.domain}"
}

output "public_ip" {
  value = aws_eip.app.public_ip
}

output "instance_id" {
  value = aws_instance.app.id
}

output "data_bucket" {
  value = aws_s3_bucket.data.bucket
}

output "ecr_repositories" {
  value = { for key, repository in aws_ecr_repository.app : key => repository.repository_url }
}

output "github_variables" {
  value = {
    AWS_REGION            = var.region
    AWS_ROLE_ARN          = aws_iam_role.github_deploy.arn
    AWS_INSTANCE_ID       = aws_instance.app.id
    AWS_ECR_REGISTRY      = local.registry
    AWS_API_REPOSITORY    = aws_ecr_repository.app["api"].name
    AWS_WORKER_REPOSITORY = aws_ecr_repository.app["worker"].name
  }
}
