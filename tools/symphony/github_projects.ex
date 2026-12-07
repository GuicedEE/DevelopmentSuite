defmodule SymphonyElixir.GitHubProjects.Adapter do
  @moduledoc "Read-only GitHub Projects v2 tracker backed by the GuicedEE pickup policy."

  @behaviour SymphonyElixir.Tracker

  alias SymphonyElixir.Config
  alias SymphonyElixir.Tracker.Issue

  @impl true
  def validate_config(%{provider: provider, active_states: active, terminal_states: terminal}) do
    with {:ok, _settings} <- provider_settings(provider),
         true <- is_list(active) and active != [] and is_list(terminal) and terminal != [],
         true <- present?(System.get_env("SYMPHONY_PROJECT_TOKEN")) do
      :ok
    else
      {:error, _reason} = error -> error
      false -> {:error, :missing_github_projects_token_or_states}
    end
  end

  @impl true
  def secret_environment_names(_settings) do
    ~w(SYMPHONY_PROJECT_TOKEN SYMPHONY_ACTIONS_TOKEN GH_TOKEN GITHUB_TOKEN GH_ENTERPRISE_TOKEN GITHUB_ENTERPRISE_TOKEN PROJECT_TOKEN DISPATCH_TOKEN)
  end

  @impl true
  def fetch_issues_by_states(states), do: fetch("states", states)

  @impl true
  def fetch_issues_by_ids(ids), do: fetch("ids", ids)

  defp fetch(_mode, []), do: {:ok, []}

  defp fetch(mode, values) do
    with {:ok, settings} <- provider_settings(Config.settings!().tracker.provider) do
      if settings.completed_file && File.regular?(settings.completed_file) do
        {:ok, []}
      else
        args = ["-B", settings.bridge, Integer.to_string(settings.project), mode, Jason.encode!(values)]
        args = if settings.only_item, do: args ++ ["--only-item", settings.only_item], else: args

        case System.cmd("python3", args, stderr_to_stdout: true) do
          {output, 0} -> decode(output)
          {_output, status} -> {:error, {:github_projects_bridge_exit, status}}
        end
      end
    end
  end

  defp provider_settings(provider) do
    project = provider["project_number"]
    bridge = resolve(provider["bridge"])
    only_item = resolve(provider["only_item"])
    completed_file = resolve(provider["completed_file"])

    cond do
      not (is_integer(project) and project > 0) ->
        {:error, :invalid_github_projects_number}

      not present?(bridge) or Path.type(bridge) != :absolute or not File.regular?(bridge) ->
        {:error, :missing_github_projects_bridge}

      is_nil(System.find_executable("python3")) ->
        {:error, :missing_github_projects_python}

      Map.has_key?(provider, "only_item") and
          not (is_binary(only_item) and Regex.match?(~r/\APVTI_[A-Za-z0-9_-]+\z/, only_item)) ->
        {:error, :invalid_github_projects_item}

      Map.has_key?(provider, "completed_file") and
          (is_nil(only_item) or not present?(completed_file) or Path.type(completed_file) != :absolute) ->
        {:error, :invalid_github_projects_completed_file}

      true ->
        {:ok, %{project: project, bridge: bridge, only_item: only_item, completed_file: completed_file}}
    end
  end

  defp resolve("$" <> variable), do: System.get_env(variable)
  defp resolve(path), do: path

  defp present?(value), do: is_binary(value) and String.trim(value) != ""

  defp decode(output) do
    case Jason.decode(output) do
      {:ok, %{"issues" => issues}} when is_list(issues) -> {:ok, Enum.map(issues, &to_issue/1)}
      {:ok, %{"error" => "github_http", "status" => status}} -> {:error, {:github_projects_http, status}}
      {:ok, %{"error" => "github_transport"}} -> {:error, :github_projects_transport}
      _ -> {:error, :invalid_github_projects_response}
    end
  end

  defp to_issue(issue) do
    %Issue{
      id: issue["id"],
      native_ref: issue["native_ref"],
      identifier: issue["identifier"],
      title: issue["title"],
      description: issue["description"],
      priority: issue["priority"],
      state: issue["state"],
      branch_name: issue["branch_name"],
      url: issue["url"],
      assignee_id: issue["assignee_id"],
      labels: issue["labels"],
      blocked_by: issue["blocked_by"],
      dispatchable: issue["dispatchable"],
      created_at: parse_time(issue["created_at"]),
      updated_at: parse_time(issue["updated_at"])
    }
  end

  defp parse_time(nil), do: nil

  defp parse_time(value) do
    case DateTime.from_iso8601(value) do
      {:ok, time, _offset} -> time
      _ -> nil
    end
  end
end
