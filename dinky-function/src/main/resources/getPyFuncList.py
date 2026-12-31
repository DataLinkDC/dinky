import ast
import hashlib
import os
import sys
import zipfile
import shutil

if len(sys.argv) < 2:
    raise Exception("Please enter the file path")

project_path = sys.argv[1]
udf_name_list = set()
UDF_NAMES = {"udf", "udaf", "udtf", "udagg"}


def get_file_md5(path):
    with open(path, "rb") as file:
        data = file.read()
    diff_check = hashlib.md5()
    diff_check.update(data)
    return diff_check.hexdigest()


def is_udf_call(node):
    if not isinstance(node, ast.Call):
        return False
    func = node.func
    if isinstance(func, ast.Name) and func.id in UDF_NAMES:
        return True
    if isinstance(func, ast.Attribute) and func.attr in UDF_NAMES:
        return True
    return False


def decorator_is_udf(decorator):
    if isinstance(decorator, ast.Name) and decorator.id in UDF_NAMES:
        return True
    if isinstance(decorator, ast.Attribute) and decorator.attr in UDF_NAMES:
        return True
    if isinstance(decorator, ast.Call):
        return is_udf_call(decorator)
    return False


def collect_udf_names(tree, module_name, names):
    for node in ast.walk(tree):
        if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef)):
            if any(decorator_is_udf(decorator) for decorator in node.decorator_list):
                names.add(module_name + "." + node.name)
        elif isinstance(node, ast.Assign) and is_udf_call(node.value):
            for target in node.targets:
                if isinstance(target, ast.Name):
                    names.add(module_name + "." + target.id)
        elif (
            isinstance(node, ast.AnnAssign)
            and isinstance(node.target, ast.Name)
            and node.value is not None
            and is_udf_call(node.value)
        ):
            names.add(module_name + "." + node.target.id)


def module_name_for(root_dir, file_path):
    root_dir = os.path.normpath(root_dir)
    rel = os.path.splitext(file_path)[0]
    rel = os.path.normpath(rel)
    if rel.startswith(root_dir + os.sep):
        rel = rel[len(root_dir) + 1 :]
    elif rel == root_dir:
        rel = os.path.basename(rel)
    return rel.replace(os.sep, ".")


def iter_python_files(root):
    entries = []
    if os.path.isdir(root):
        for dirpath, _, filenames in os.walk(root):
            for filename in filenames:
                if filename.endswith(".py"):
                    file_path = os.path.join(dirpath, filename)
                    entries.append((module_name_for(root, file_path), file_path))
    elif root.endswith(".py"):
        file_dir = os.path.dirname(root) or "."
        entries.append((module_name_for(file_dir, root), root))
    elif root.endswith(".zip"):
        import appdirs
        tmp_dir = appdirs.user_cache_dir()
        unzip_file_path = os.path.normpath(tmp_dir + "/dinky/udf_parse/" + get_file_md5(root))
        if os.path.exists(unzip_file_path):
            shutil.rmtree(unzip_file_path)
        with zipfile.ZipFile(root) as file:
            file.extractall(unzip_file_path)
        for dirpath, _, filenames in os.walk(unzip_file_path):
            for filename in filenames:
                if filename.endswith(".py"):
                    file_path = os.path.join(dirpath, filename)
                    entries.append((module_name_for(unzip_file_path, file_path), file_path))
    return entries


if __name__ == "__main__":
    for module_name, file_path in iter_python_files(project_path):
        try:
            with open(file_path, "r", encoding="utf-8") as source_file:
                tree = ast.parse(source_file.read(), filename=file_path)
            collect_udf_names(tree, module_name, udf_name_list)
        except Exception:
            pass
    print(",".join(udf_name_list))
